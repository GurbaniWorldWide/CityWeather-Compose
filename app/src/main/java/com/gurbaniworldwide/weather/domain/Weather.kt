package com.gurbaniworldwide.weather.domain

import java.time.LocalDate

data class City(
    val id: Long,
    val name: String,
    val region: String,
    val latitude: Double,
    val longitude: Double,
)

enum class Condition { CLEAR, CLOUDY, FOG, RAIN, SNOW, STORM, UNKNOWN }

data class DayForecast(val date: LocalDate, val condition: Condition, val low: Double, val high: Double)

data class Forecast(
    val temperature: Double,
    val windSpeed: Double,
    val condition: Condition,
    val days: List<DayForecast>,
)

/** Maps the WMO weather codes documented by Open-Meteo to the conditions shown in the app. */
fun conditionForCode(code: Int): Condition = when (code) {
    0, 1 -> Condition.CLEAR
    2, 3 -> Condition.CLOUDY
    45, 48 -> Condition.FOG
    in 51..67, in 80..82 -> Condition.RAIN
    in 71..77, 85, 86 -> Condition.SNOW
    in 95..99 -> Condition.STORM
    else -> Condition.UNKNOWN
}
