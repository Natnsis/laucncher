package dev.nati.launcher.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.LocationManager
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

data class Weather(
    val tempC: Double,
    val code: Int,
    val windKmh: Double,
    val humidity: Int,
    val city: String,
    val country: String,
    val updatedAt: Long,
    val isDay: Boolean = true,
    /** Today's sunrise and sunset as local "HH:mm", empty when unknown. */
    val sunrise: String = "",
    val sunset: String = "",
) {
    val condition: String get() = WeatherCodes.describe(code)
}

/**
 * Open-Meteo (no API key). Location = manual city (geocoded through Open-Meteo) or the last known
 * coarse location. The last result is cached so the home screen has something offline.
 */
class WeatherRepository(
    private val context: Context,
    private val scope: CoroutineScope,
    private val settings: SettingsRepository,
) {
    private val prefs = context.getSharedPreferences("weather_cache", Context.MODE_PRIVATE)
    private val _weather = MutableStateFlow(readCache())
    val weather: StateFlow<Weather?> = _weather.asStateFlow()
    private val mutex = Mutex()

    init {
        scope.launch {
            settings.settings.distinctUntilChangedBy { it.manualCity }.collect { refresh(force = true) }
        }
        scope.launch {
            while (true) {
                delay(REFRESH_MS)
                refresh(force = true)
            }
        }
    }

    fun refreshIfStale() {
        val w = _weather.value
        if (w == null || System.currentTimeMillis() - w.updatedAt > REFRESH_MS) scope.launch { refresh(force = true) }
    }

    suspend fun refresh(force: Boolean) = mutex.withLock {
        if (!force && _weather.value != null) return@withLock
        scope.launch(Dispatchers.IO) {
            runCatching { fetch() }
                .onSuccess { w -> if (w != null) { _weather.value = w; writeCache(w) } }
                .onFailure { Log.w(TAG, "weather refresh failed", it) }
        }
    }

    private fun fetch(): Weather? {
        val city = settings.settings.value.manualCity
        val place = if (city.isNotBlank()) geocodeCity(city) else lastKnownPlace()
        place ?: return null
        val url = "https://api.open-meteo.com/v1/forecast?latitude=${place.lat}&longitude=${place.lon}" +
            "&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m,is_day&wind_speed_unit=kmh" +
            "&daily=sunrise,sunset&forecast_days=1&timezone=auto"
        val json = JSONObject(httpGet(url))
        val current = json.getJSONObject("current")
        val daily = json.optJSONObject("daily")
        // "2026-12-13T06:21" → "06:21"
        fun dailyTime(key: String) = daily?.optJSONArray(key)?.optString(0).orEmpty().substringAfter('T', "")
        return Weather(
            tempC = current.optDouble("temperature_2m"),
            code = current.optInt("weather_code"),
            windKmh = current.optDouble("wind_speed_10m"),
            humidity = current.optInt("relative_humidity_2m"),
            city = place.city,
            country = place.country,
            updatedAt = System.currentTimeMillis(),
            isDay = current.optInt("is_day", 1) == 1,
            sunrise = dailyTime("sunrise"),
            sunset = dailyTime("sunset"),
        )
    }

    private data class Place(val lat: Double, val lon: Double, val city: String, val country: String)

    private fun geocodeCity(name: String): Place? {
        val q = URLEncoder.encode(name, "UTF-8")
        val results = JSONObject(httpGet("https://geocoding-api.open-meteo.com/v1/search?name=$q&count=1&language=en"))
            .optJSONArray("results") ?: return null
        if (results.length() == 0) return null
        val r = results.getJSONObject(0)
        return Place(r.getDouble("latitude"), r.getDouble("longitude"), r.optString("name"), r.optString("country"))
    }

    @SuppressLint("MissingPermission")
    private fun lastKnownPlace(): Place? {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) return null
        val lm = context.getSystemService(LocationManager::class.java)
        val loc = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER, LocationManager.GPS_PROVIDER)
            .mapNotNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }
            .maxByOrNull { it.time } ?: return null
        @Suppress("DEPRECATION")
        val address = runCatching {
            Geocoder(context, Locale.getDefault()).getFromLocation(loc.latitude, loc.longitude, 1)?.firstOrNull()
        }.getOrNull()
        return Place(
            loc.latitude, loc.longitude,
            address?.locality ?: address?.subAdminArea ?: address?.adminArea.orEmpty(),
            address?.countryName.orEmpty(),
        )
    }

    private fun httpGet(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 10_000
        conn.readTimeout = 10_000
        return try {
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun writeCache(w: Weather) = prefs.edit {
        putFloat("t", w.tempC.toFloat()); putInt("c", w.code); putFloat("w", w.windKmh.toFloat())
        putInt("h", w.humidity); putString("city", w.city); putString("country", w.country)
        putLong("at", w.updatedAt); putBoolean("day", w.isDay)
        putString("rise", w.sunrise); putString("set", w.sunset)
    }

    private fun readCache(): Weather? {
        if (!prefs.contains("at")) return null
        return Weather(
            prefs.getFloat("t", 0f).toDouble(), prefs.getInt("c", 0), prefs.getFloat("w", 0f).toDouble(),
            prefs.getInt("h", 0), prefs.getString("city", "").orEmpty(), prefs.getString("country", "").orEmpty(),
            prefs.getLong("at", 0), prefs.getBoolean("day", true),
            prefs.getString("rise", "").orEmpty(), prefs.getString("set", "").orEmpty(),
        )
    }

    companion object {
        private const val TAG = "Weather"
        private const val REFRESH_MS = 30 * 60 * 1000L
    }
}

object WeatherCodes {
    fun describe(code: Int): String = when (code) {
        0 -> "clear sky"
        1 -> "mainly clear"
        2 -> "partly cloudy"
        3 -> "overcast"
        45, 48 -> "fog"
        51, 53, 55 -> "drizzle"
        56, 57 -> "freezing drizzle"
        61 -> "slight rain"
        63 -> "moderate rain"
        65 -> "heavy rain"
        66, 67 -> "freezing rain"
        71 -> "slight snow"
        73 -> "moderate snow"
        75 -> "heavy snow"
        77 -> "snow grains"
        80, 81, 82 -> "rain showers"
        85, 86 -> "snow showers"
        95 -> "thunderstorm"
        96, 99 -> "thunderstorm with hail"
        else -> "unknown"
    }

    enum class Kind { CLEAR, PARTLY, CLOUD, FOG, RAIN, SNOW, STORM }

    fun kind(code: Int): Kind = when (code) {
        0, 1 -> Kind.CLEAR
        2 -> Kind.PARTLY
        3 -> Kind.CLOUD
        45, 48 -> Kind.FOG
        in 51..67, in 80..82 -> Kind.RAIN
        in 71..77, 85, 86 -> Kind.SNOW
        in 95..99 -> Kind.STORM
        else -> Kind.PARTLY
    }
}
