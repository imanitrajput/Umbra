package com.samsara.umbra.engine

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

data class WeatherSnapshot(
    val temperatureCelsius: Int,
    val conditionLabel: String,
    val highCelsius: Int?,
    val lowCelsius: Int?,
    val updatedAtMs: Long
)

class WeatherProvider(private val context: Context) {

    private val appContext = context.applicationContext
    private var cachedSnapshot: WeatherSnapshot? = null

    fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    suspend fun fetchHourlyCachedWeather(): WeatherSnapshot? = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val cached = cachedSnapshot
        if (cached != null && now - cached.updatedAtMs < CACHE_TTL_MS) {
            return@withContext cached
        }
        if (!hasLocationPermission()) return@withContext cached

        val location = resolveCoarseLocation() ?: return@withContext cached
        val fresh = runCatching { queryOpenMeteo(location.latitude, location.longitude, now) }
            .getOrNull()
        if (fresh != null) {
            cachedSnapshot = fresh
        }
        fresh ?: cached
    }

    @SuppressLint("MissingPermission")
    private fun resolveCoarseLocation(): Location? {
        val lm = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        return providers.firstNotNullOfOrNull { provider ->
            runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
        }
    }

    private fun queryOpenMeteo(lat: Double, lon: Double, nowMs: Long): WeatherSnapshot? {
        val urlString =
            "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,weather_code&daily=temperature_2m_max,temperature_2m_min&forecast_days=1"
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 5_000
            readTimeout = 5_000
            requestMethod = "GET"
        }
        return try {
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val current = json.getJSONObject("current")
            val temp = current.getDouble("temperature_2m").roundToInt()
            val code = current.optInt("weather_code", 0)
            val daily = json.optJSONObject("daily")
            val high = daily?.optJSONArray("temperature_2m_max")?.optDouble(0)?.roundToInt()
            val low = daily?.optJSONArray("temperature_2m_min")?.optDouble(0)?.roundToInt()
            WeatherSnapshot(
                temperatureCelsius = temp,
                conditionLabel = wmoCodeToLabel(code),
                highCelsius = high,
                lowCelsius = low,
                updatedAtMs = nowMs
            )
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        private const val CACHE_TTL_MS = 60L * 60L * 1000L

        fun wmoCodeToLabel(code: Int): String = when (code) {
            0 -> "CLEAR"
            1, 2 -> "PARTLY CLOUDY"
            3 -> "OVERCAST"
            45, 48 -> "FOG"
            51, 53, 55 -> "DRIZZLE"
            61, 63, 65 -> "RAIN"
            71, 73, 75 -> "SNOW"
            80, 81, 82 -> "SHOWERS"
            95, 96, 99 -> "STORM"
            else -> "CALM"
        }
    }
}
