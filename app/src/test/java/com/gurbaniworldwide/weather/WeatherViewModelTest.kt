package com.gurbaniworldwide.weather

import com.gurbaniworldwide.weather.data.Outcome
import com.gurbaniworldwide.weather.data.WeatherRepository
import com.gurbaniworldwide.weather.domain.City
import com.gurbaniworldwide.weather.domain.Condition
import com.gurbaniworldwide.weather.domain.Forecast
import com.gurbaniworldwide.weather.ui.Content
import com.gurbaniworldwide.weather.ui.WeatherViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

private val oslo = City(1, "Oslo", "Norway", 59.9, 10.7)
private val sunny = Forecast(20.0, 5.0, Condition.CLEAR, emptyList())

private class FakeRepository : WeatherRepository {
    val queries = mutableListOf<String>()
    var forecast: Outcome<Forecast> = Outcome.Success(sunny)

    override suspend fun searchCities(query: String): Outcome<List<City>> {
        queries += query
        return Outcome.Success(listOf(oslo))
    }

    override suspend fun forecast(city: City) = forecast
}

@OptIn(ExperimentalCoroutinesApi::class)
class WeatherViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeRepository()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `fast typing sends one request for the final text`() = runTest(dispatcher) {
        val vm = WeatherViewModel(repository)
        vm.search("Os")
        advanceTimeBy(100)
        vm.search("Osl")
        advanceTimeBy(100)
        vm.search("Oslo ")
        advanceUntilIdle()

        assertEquals(listOf("Oslo"), repository.queries)
        assertEquals(Content.Cities(listOf(oslo)), vm.uiState.value.content)
    }

    @Test
    fun `clearing the text cancels the pending search`() = runTest(dispatcher) {
        val vm = WeatherViewModel(repository)
        vm.search("Oslo")
        vm.search("")
        advanceUntilIdle()

        assertEquals(emptyList<String>(), repository.queries)
        assertEquals(Content.Hint, vm.uiState.value.content)
    }

    @Test
    fun `retry repeats the failed forecast`() = runTest(dispatcher) {
        val vm = WeatherViewModel(repository)
        repository.forecast = Outcome.Failure(Outcome.Reason.OFFLINE)
        vm.select(oslo)
        advanceUntilIdle()
        assertEquals(Content.Error(Outcome.Reason.OFFLINE), vm.uiState.value.content)

        repository.forecast = Outcome.Success(sunny)
        vm.retry()
        advanceUntilIdle()
        assertEquals(Content.Weather(oslo, sunny), vm.uiState.value.content)
    }
}
