package com.gurbaniworldwide.weather

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.gurbaniworldwide.weather.ui.WeatherScreen
import com.gurbaniworldwide.weather.ui.WeatherTheme
import com.gurbaniworldwide.weather.ui.WeatherViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: WeatherViewModel by viewModels {
        WeatherViewModel.factory((application as WeatherApplication).repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WeatherTheme {
                WeatherScreen(viewModel)
            }
        }
    }
}
