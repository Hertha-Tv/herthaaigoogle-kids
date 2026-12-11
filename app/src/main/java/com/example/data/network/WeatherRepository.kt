package com.example.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import kotlin.math.roundToInt

data class BerlinWeather(
    val temperatureC: Int,
    val conditionLabel: String,
    val weatherCode: Int,
    val isLoaded: Boolean = true
)

class WeatherRepository {
    private val client = HttpClientProvider.client

    suspend fun fetchBerlinWeather(): BerlinWeather? = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("https://api.open-meteo.com/v1/forecast?latitude=52.52&longitude=13.405&current=temperature_2m,weather_code&timezone=Europe%2FBerlin")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val json = JSONObject(resp.body?.string().orEmpty())
                val current = json.optJSONObject("current") ?: return@use null
                val temp = current.optDouble("temperature_2m", 0.0).roundToInt()
                val code = current.optInt("weather_code", 0)
                BerlinWeather(
                    temperatureC = temp,
                    conditionLabel = mapWmoCodeToGerman(code),
                    weatherCode = code
                )
            }
        }.getOrNull()
    }

    private fun mapWmoCodeToGerman(code: Int): String = when (code) {
        0 -> "Klar"
        1, 2 -> "Heiter"
        3 -> "Bewölkt"
        45, 48 -> "Nebel"
        51, 53, 55 -> "Nieselregen"
        61, 63, 65 -> "Regen"
        71, 73, 75 -> "Schnee"
        80, 81, 82 -> "Schauer"
        95, 96, 99 -> "Gewitter"
        else -> "Berlin"
    }
}
