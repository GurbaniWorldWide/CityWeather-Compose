package com.gurbaniworldwide.weather

import android.app.Application
import com.gurbaniworldwide.weather.data.OpenMeteoRepository
import com.gurbaniworldwide.weather.data.WeatherRepository
import com.gurbaniworldwide.weather.data.createApi
import okhttp3.OkHttpClient

class WeatherApplication : Application() {
    val repository: WeatherRepository by lazy {
        val client = OkHttpClient()
        OpenMeteoRepository(
            geocoding = createApi("https://geocoding-api.open-meteo.com/", client),
            forecasts = createApi("https://api.open-meteo.com/", client),
        )
    }
}
