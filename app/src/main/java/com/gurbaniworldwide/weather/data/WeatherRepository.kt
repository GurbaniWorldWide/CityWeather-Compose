package com.gurbaniworldwide.weather.data

import com.gurbaniworldwide.weather.domain.City
import com.gurbaniworldwide.weather.domain.DayForecast
import com.gurbaniworldwide.weather.domain.Forecast
import com.gurbaniworldwide.weather.domain.conditionForCode
import java.io.IOException
import java.time.LocalDate
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

sealed interface Outcome<out T> {
    data class Success<T>(val value: T) : Outcome<T>
    data class Failure(val reason: Reason) : Outcome<Nothing>

    enum class Reason { OFFLINE, SERVER }
}

interface WeatherRepository {
    suspend fun searchCities(query: String): Outcome<List<City>>
    suspend fun forecast(city: City): Outcome<Forecast>
}

class OpenMeteoRepository(
    private val geocoding: GeocodingApi,
    private val forecasts: ForecastApi,
) : WeatherRepository {
    override suspend fun searchCities(query: String) = request {
        geocoding.search(query).results.map { it.toDomain() }
    }

    override suspend fun forecast(city: City) = request {
        forecasts.forecast(city.latitude, city.longitude).toDomain()
    }

    /** Only expected failures are caught, so coroutine cancellation and bugs still propagate. */
    private inline fun <T> request(block: () -> T): Outcome<T> = try {
        Outcome.Success(block())
    } catch (_: IOException) {
        Outcome.Failure(Outcome.Reason.OFFLINE)
    } catch (_: HttpException) {
        Outcome.Failure(Outcome.Reason.SERVER)
    } catch (_: SerializationException) {
        Outcome.Failure(Outcome.Reason.SERVER)
    }
}

private fun CityDto.toDomain() = City(
    id = id,
    name = name,
    region = listOfNotNull(admin1, country).distinct().joinToString(", "),
    latitude = latitude,
    longitude = longitude,
)

private fun ForecastDto.toDomain() = Forecast(
    temperature = current.temperature,
    windSpeed = current.windSpeed,
    condition = conditionForCode(current.weatherCode),
    days = daily.time.indices.map { i ->
        DayForecast(
            date = LocalDate.parse(daily.time[i]),
            condition = conditionForCode(daily.weatherCode[i]),
            low = daily.low[i],
            high = daily.high[i],
        )
    },
)
