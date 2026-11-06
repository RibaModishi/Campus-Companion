package com.campuscompanion.api.services

import com.campuscompanion.api.config.AppConfig
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.slf4j.LoggerFactory

@Serializable
data class WeatherSnapshot(
    val condition: String,        // normalised, e.g. "RAIN", "CLEAR", "HOT", "COLD", "WIND"
    val rawDescription: String,
    val temperatureCelsius: Double,
    val feelsLikeCelsius: Double,
    val humidityPercent: Int,
    val windSpeedMs: Double,
    val placeName: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val isMock: Boolean = false
)

@Serializable
private data class OpenWeatherResponse(
    val weather: List<WeatherEntry> = emptyList(),
    val main: MainEntry,
    val wind: WindEntry = WindEntry(),
    val name: String? = null
)

@Serializable
private data class WeatherEntry(val main: String, val description: String)

@Serializable
private data class MainEntry(
    val temp: Double,
    @SerialName("feels_like") val feelsLike: Double? = null,
    val humidity: Int = 0
)

@Serializable
private data class WindEntry(val speed: Double = 0.0)

/**
 * Fetches current weather for the campus coordinates from OpenWeather and
 * normalises it into the small set of conditions Riba's recommendation rules
 * (isIndoor / isCovered / hasAirConditioning / isOutdoor) key off.
 *
 * If OPENWEATHER_API_KEY is not configured, returns a clearly-labelled mock
 * snapshot (overridable via the `mockCondition` query param on the route) so
 * the endpoint remains testable end-to-end before a real key is obtained.
 */
class WeatherService {

    private val logger = LoggerFactory.getLogger(WeatherService::class.java)

    private val client = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    suspend fun currentWeather(
        mockCondition: String? = null,
        latitude: Double? = null,
        longitude: Double? = null
    ): WeatherSnapshot {
        // Explicit mock for demos/tests always wins.
        if (!mockCondition.isNullOrBlank()) {
            return mockSnapshot(mockCondition.uppercase())
        }

        val lat = latitude ?: AppConfig.campusLatitude
        val lon = longitude ?: AppConfig.campusLongitude

        val apiKey = AppConfig.openWeatherApiKey
        if (apiKey == null) {
            logger.warn("OPENWEATHER_API_KEY not set - returning mock weather condition CLEAR")
            return mockSnapshot("CLEAR", latitude = lat, longitude = lon)
        }

        return try {
            logger.info("Fetching OpenWeather for lat={}, lon={}", lat, lon)
            val response: OpenWeatherResponse = client.get("https://api.openweathermap.org/data/2.5/weather") {
                parameter("lat", lat)
                parameter("lon", lon)
                parameter("appid", apiKey)
                parameter("units", "metric")
            }.body()

            val main = response.weather.firstOrNull()?.main?.uppercase() ?: "CLEAR"
            val temp = response.main.temp
            val feels = response.main.feelsLike ?: temp
            val wind = response.wind.speed
            WeatherSnapshot(
                condition = normaliseCondition(main, temp, wind),
                rawDescription = response.weather.firstOrNull()?.description ?: main,
                temperatureCelsius = temp,
                feelsLikeCelsius = feels,
                humidityPercent = response.main.humidity.coerceIn(0, 100),
                windSpeedMs = wind,
                placeName = response.name?.takeIf { it.isNotBlank() },
                latitude = lat,
                longitude = lon,
                isMock = false
            )
        } catch (ex: Exception) {
            logger.error("Failed to fetch weather from OpenWeather, falling back to mock CLEAR: {}", ex.message)
            mockSnapshot(
                condition = "CLEAR",
                note = "OpenWeather call failed (${ex.message}). New keys can take up to 2 hours to activate.",
                latitude = lat,
                longitude = lon
            )
        }
    }

    private fun mockSnapshot(
        condition: String,
        note: String = "Mock weather ($condition) - set OPENWEATHER_API_KEY for live data",
        latitude: Double? = null,
        longitude: Double? = null
    ): WeatherSnapshot {
        val temp = when (condition) {
            "HOT" -> 32.0
            "COLD" -> 8.0
            "RAIN", "THUNDERSTORM" -> 18.0
            "WIND" -> 20.0
            else -> 22.0
        }
        val wind = if (condition == "WIND") 12.0 else 3.0
        val humidity = when (condition) {
            "RAIN", "THUNDERSTORM" -> 88
            "HOT" -> 35
            "COLD" -> 55
            "WIND" -> 45
            else -> 60
        }
        return WeatherSnapshot(
            condition = condition,
            rawDescription = note,
            temperatureCelsius = temp,
            feelsLikeCelsius = temp + if (condition == "WIND") -2.0 else 1.0,
            humidityPercent = humidity,
            windSpeedMs = wind,
            placeName = null,
            latitude = latitude,
            longitude = longitude,
            isMock = true
        )
    }

    /** Maps OpenWeather's raw `main` field + temperature/wind onto our 5 recommendation buckets. */
    private fun normaliseCondition(rawMain: String, tempCelsius: Double, windSpeedMs: Double): String {
        return when {
            rawMain.contains("RAIN") || rawMain.contains("THUNDERSTORM") || rawMain.contains("DRIZZLE") -> "RAIN"
            windSpeedMs >= 10.0 -> "WIND"
            tempCelsius >= 28.0 -> "HOT"
            tempCelsius <= 12.0 -> "COLD"
            else -> "CLEAR"
        }
    }
}
