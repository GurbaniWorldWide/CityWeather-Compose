package com.gurbaniworldwide.weather.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gurbaniworldwide.weather.R
import com.gurbaniworldwide.weather.data.Outcome
import com.gurbaniworldwide.weather.domain.City
import com.gurbaniworldwide.weather.domain.Condition
import com.gurbaniworldwide.weather.domain.DayForecast
import com.gurbaniworldwide.weather.domain.Forecast
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun WeatherScreen(viewModel: WeatherViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current

    Scaffold { insets ->
        LazyColumn(
            modifier = Modifier.padding(insets).imePadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "search") {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = viewModel::search,
                    label = { Text(stringResource(R.string.search_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            when (val content = state.content) {
                Content.Hint -> item { Text(stringResource(R.string.search_hint)) }
                Content.Loading -> item { Loading() }
                is Content.Error -> item { ErrorMessage(content.reason, viewModel::retry) }
                is Content.Cities -> {
                    if (content.cities.isEmpty()) {
                        item { Text(stringResource(R.string.no_cities)) }
                    }
                    items(content.cities, key = { it.id }) { city ->
                        CityRow(city) {
                            focusManager.clearFocus()
                            viewModel.select(city)
                        }
                    }
                }
                is Content.Weather -> {
                    item { CurrentWeather(content.city, content.forecast) }
                    items(content.forecast.days, key = { it.date.toString() }) { DayRow(it) }
                    item {
                        Text(
                            stringResource(R.string.attribution),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Loading() {
    val label = stringResource(R.string.loading)
    CircularProgressIndicator(Modifier.semantics { contentDescription = label })
}

@Composable
private fun ErrorMessage(reason: Outcome.Reason, onRetry: () -> Unit) {
    val message = when (reason) {
        Outcome.Reason.OFFLINE -> R.string.error_offline
        Outcome.Reason.SERVER -> R.string.error_server
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(message))
        Button(onClick = onRetry) { Text(stringResource(R.string.retry)) }
    }
}

@Composable
private fun CityRow(city: City, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp)) {
        Text(city.name, style = MaterialTheme.typography.titleMedium)
        Text(
            city.region,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CurrentWeather(city: City, forecast: Forecast) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(city.name, style = MaterialTheme.typography.titleLarge)
            Text(city.region, style = MaterialTheme.typography.bodyMedium)
            Text(
                stringResource(R.string.temperature, forecast.temperature.roundToInt()),
                style = MaterialTheme.typography.displayLarge,
            )
            Text(stringResource(forecast.condition.label), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.wind, forecast.windSpeed.roundToInt()))
        }
    }
}

@Composable
private fun DayRow(day: DayForecast) {
    val format = remember { DateTimeFormatter.ofPattern("EEE d") }
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(day.date.format(format), Modifier.weight(1f))
        Text(stringResource(day.condition.label), Modifier.weight(1f))
        Text(
            stringResource(R.string.low_high, day.low.roundToInt(), day.high.roundToInt()),
            Modifier.weight(1f),
            textAlign = TextAlign.End,
        )
    }
}

@get:StringRes
private val Condition.label: Int
    get() = when (this) {
        Condition.CLEAR -> R.string.condition_clear
        Condition.CLOUDY -> R.string.condition_cloudy
        Condition.FOG -> R.string.condition_fog
        Condition.RAIN -> R.string.condition_rain
        Condition.SNOW -> R.string.condition_snow
        Condition.STORM -> R.string.condition_storm
        Condition.UNKNOWN -> R.string.condition_unknown
    }
