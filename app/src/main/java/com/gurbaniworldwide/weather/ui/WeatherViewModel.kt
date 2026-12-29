package com.gurbaniworldwide.weather.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gurbaniworldwide.weather.data.Outcome
import com.gurbaniworldwide.weather.data.WeatherRepository
import com.gurbaniworldwide.weather.domain.City
import com.gurbaniworldwide.weather.domain.Forecast
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface Content {
    data object Hint : Content
    data object Loading : Content
    data class Cities(val cities: List<City>) : Content
    data class Weather(val city: City, val forecast: Forecast) : Content
    data class Error(val reason: Outcome.Reason) : Content
}

data class WeatherUiState(val query: String = "", val content: Content = Content.Hint)

class WeatherViewModel(private val repository: WeatherRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(WeatherUiState())
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private var job: Job? = null
    private var retryAction: () -> Unit = {}

    fun search(query: String) {
        _uiState.update { it.copy(query = query) }
        val name = query.trim()
        if (name.length < MIN_QUERY_LENGTH) {
            job?.cancel()
            show(Content.Hint)
            return
        }
        load(retry = { search(query) }) {
            delay(DEBOUNCE_MS)
            repository.searchCities(name).toContent { Content.Cities(it) }
        }
    }

    fun select(city: City) {
        _uiState.update { it.copy(query = city.name) }
        load(retry = { select(city) }) {
            repository.forecast(city).toContent { Content.Weather(city, it) }
        }
    }

    fun retry() = retryAction()

    /** Cancels the previous request, so a slow old response can never replace a newer one. */
    private fun load(retry: () -> Unit, request: suspend () -> Content) {
        job?.cancel()
        retryAction = retry
        show(Content.Loading)
        job = viewModelScope.launch { show(request()) }
    }

    private fun show(content: Content) = _uiState.update { it.copy(content = content) }

    companion object {
        const val DEBOUNCE_MS = 300L
        private const val MIN_QUERY_LENGTH = 2

        fun factory(repository: WeatherRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { WeatherViewModel(repository) }
        }
    }
}

private fun <T> Outcome<T>.toContent(onSuccess: (T) -> Content): Content = when (this) {
    is Outcome.Success -> onSuccess(value)
    is Outcome.Failure -> Content.Error(reason)
}
