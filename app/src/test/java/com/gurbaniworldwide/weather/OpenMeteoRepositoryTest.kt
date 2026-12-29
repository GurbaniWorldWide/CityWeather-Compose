package com.gurbaniworldwide.weather

import com.gurbaniworldwide.weather.data.OpenMeteoRepository
import com.gurbaniworldwide.weather.data.Outcome
import com.gurbaniworldwide.weather.data.createApi
import com.gurbaniworldwide.weather.domain.City
import com.gurbaniworldwide.weather.domain.Condition
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class OpenMeteoRepositoryTest {
    private val server = MockWebServer()
    private lateinit var repository: OpenMeteoRepository
    private val oslo = City(1, "Oslo", "Norway", 59.9, 10.7)

    @Before
    fun setUp() {
        server.start()
        val url = server.url("/").toString()
        val client = OkHttpClient()
        repository = OpenMeteoRepository(createApi(url, client), createApi(url, client))
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun `maps cities and removes a repeated region`() = runBlocking {
        server.enqueue(
            MockResponse().setBody(
                """{"results":[{"id":7,"name":"Singapore","latitude":1.3,"longitude":103.8,
                    "country":"Singapore","admin1":"Singapore","elevation":15}]}""",
            ),
        )
        assertEquals(
            Outcome.Success(listOf(City(7, "Singapore", "Singapore", 1.3, 103.8))),
            repository.searchCities("Singapore"),
        )
        assertEquals("/v1/search?name=Singapore&count=8", server.takeRequest().path)
    }

    @Test
    fun `a response without results is an empty list`() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"generationtime_ms":0.5}"""))
        assertEquals(Outcome.Success(emptyList<City>()), repository.searchCities("zzzz"))
    }

    @Test
    fun `maps the forecast`() = runBlocking {
        server.enqueue(
            MockResponse().setBody(
                """{"current":{"temperature_2m":-3.4,"weather_code":71,"wind_speed_10m":12.0},
                    "daily":{"time":["2026-01-05"],"weather_code":[3],
                    "temperature_2m_max":[-1.0],"temperature_2m_min":[-8.0]}}""",
            ),
        )
        val forecast = (repository.forecast(oslo) as Outcome.Success).value
        assertEquals(Condition.SNOW, forecast.condition)
        assertEquals(LocalDate.of(2026, 1, 5), forecast.days.single().date)
        assertEquals(Condition.CLOUDY, forecast.days.single().condition)
    }

    @Test
    fun `server errors and malformed data are server failures`() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(503))
        server.enqueue(MockResponse().setBody("""{"current":{}}"""))
        repeat(2) {
            assertEquals(Outcome.Failure(Outcome.Reason.SERVER), repository.forecast(oslo))
        }
    }

    @Test
    fun `a dropped connection is an offline failure`() = runBlocking {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AFTER_REQUEST))
        assertEquals(Outcome.Failure(Outcome.Reason.OFFLINE), repository.forecast(oslo))
    }
}
