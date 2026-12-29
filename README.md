# City Weather

[![CI](https://github.com/GurbaniWorldWide/CityWeather-Compose/actions/workflows/ci.yml/badge.svg)](https://github.com/GurbaniWorldWide/CityWeather-Compose/actions/workflows/ci.yml)

An Android app that finds any city and shows its current weather and seven-day forecast. Built with Kotlin, Jetpack Compose, Retrofit and coroutines.

It uses the free [Open-Meteo](https://open-meteo.com/) API, so **no API key is needed**: clone it and run.

<img src="docs/screenshot.png" width="280" alt="Current weather and seven-day forecast for Amsterdam">

## Features

- City search as you type
- Current conditions and a seven-day forecast
- Separate messages for connection and server problems, with retry
- Light and dark themes

## Architecture

```mermaid
flowchart LR
    UI[Compose UI] -- actions --> VM[WeatherViewModel]
    VM -- StateFlow --> UI
    VM --> R[WeatherRepository]
    R --> API[Retrofit / Open-Meteo]
```

Some decisions worth noting:

- **Search is debounced and each new request cancels the last one**, so a slow old response cannot replace a newer one.
- **Failures are typed values, not exceptions.** Only expected errors are caught, so coroutine cancellation still works.
- **The network layer is tested against a real local HTTP server** (MockWebServer), including dropped connections and malformed JSON.

## Build and test

Requires JDK 17 or 21 and Android SDK 36.

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

Weather data by [Open-Meteo.com](https://open-meteo.com/), licensed under CC BY 4.0.
