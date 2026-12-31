package com.lichviet.app.core

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class WeatherLocationOption(
    val name: String,
    val lat: Double,
    val lon: Double
)

data class WeatherInfo(
    val locationName: String,
    val temperatureC: Double,
    val weatherCode: Int,
    val windSpeedKmh: Double,
    val updatedTimeText: String,
    val fetchedAtMillis: Long,
    val isFromCache: Boolean = false
)

object WeatherService {
    private const val PREF_NAME = "lich_viet_weather_cache"
    private const val CACHE_TTL_MS = 30 * 60 * 1000L // 30 phút

    val PRESET_LOCATIONS = listOf(
        WeatherLocationOption("Xã Vạn An, Nghệ An", 18.6980, 105.5040),
        WeatherLocationOption("TP. Vinh, Nghệ An", 18.6796, 105.6813),
        WeatherLocationOption("Hà Nội", 21.0285, 105.8542),
        WeatherLocationOption("TP. Hồ Chí Minh", 10.8231, 106.6297),
        WeatherLocationOption("Đà Nẵng", 16.0544, 108.2022),
        WeatherLocationOption("Huế", 16.4637, 107.5909),
        WeatherLocationOption("Hải Phòng", 20.8449, 106.6881),
        WeatherLocationOption("Cần Thơ", 10.0452, 105.7469),
        WeatherLocationOption("Thanh Hóa", 19.8067, 105.7852),
        WeatherLocationOption("Hà Tĩnh", 18.3560, 105.8877),
        WeatherLocationOption("Nha Trang, Khánh Hòa", 12.2388, 109.1967),
        WeatherLocationOption("Đà Lạt, Lâm Đồng", 11.9404, 108.4583)
    )

    fun describeWeatherCode(code: Int): Pair<String, String> = when (code) {
        0 -> "☀️" to "Trời quang"
        1 -> "🌤️" to "Nắng nhẹ"
        2 -> "⛅" to "Ít mây"
        3 -> "☁️" to "Nhiều mây"
        45, 48 -> "🌫️" to "Sương mù"
        51, 53, 55, 56, 57 -> "🌦️" to "Mưa phùn"
        61, 63, 65, 66, 67, 80, 81, 82 -> "🌧️" to "Có mưa"
        71, 73, 75, 77, 85, 86 -> "❄️" to "Tuyết"
        95, 96, 99 -> "⛈️" to "Mưa dông"
        else -> "🌡️" to "Thời tiết"
    }

    fun getCachedWeather(
        context: Context,
        lat: Double,
        lon: Double,
        locationName: String
    ): WeatherInfo? {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val cacheKey = String.format(Locale.US, "%.4f_%.4f", lat, lon)
        val cachedJson = prefs.getString("json_$cacheKey", null) ?: return null
        val cachedAt = prefs.getLong("ts_$cacheKey", 0L)
        return parseWeatherJson(cachedJson, locationName, cachedAt, isFromCache = true)
    }

    suspend fun fetchCurrentWeather(
        context: Context,
        lat: Double,
        lon: Double,
        locationName: String,
        forceRefresh: Boolean = false
    ): WeatherInfo? = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val cacheKey = String.format(Locale.US, "%.4f_%.4f", lat, lon)
        val cachedJson = prefs.getString("json_$cacheKey", null)
        val cachedAt = prefs.getLong("ts_$cacheKey", 0L)
        val now = System.currentTimeMillis()

        if (!forceRefresh && cachedJson != null && (now - cachedAt) < CACHE_TTL_MS) {
            parseWeatherJson(cachedJson, locationName, cachedAt, isFromCache = true)?.let { return@withContext it }
        }

        val fresh = runCatching {
            val urlStr = String.format(
                Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,weather_code,wind_speed_10m&timezone=Asia%%2FBangkok",
                lat, lon
            )
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
            }
            if (conn.responseCode == 200) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        }.getOrNull()

        if (fresh != null) {
            val parsed = parseWeatherJson(fresh, locationName, now, isFromCache = false)
            if (parsed != null) {
                prefs.edit()
                    .putString("json_$cacheKey", fresh)
                    .putLong("ts_$cacheKey", now)
                    .apply()
                return@withContext parsed
            }
        }

        // Fallback to stale cache if offline
        if (cachedJson != null) {
            return@withContext parseWeatherJson(cachedJson, locationName, cachedAt, isFromCache = true)
        }
        null
    }

    suspend fun searchLocations(query: String): List<WeatherLocationOption> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.length < 2) return@withContext emptyList()
        runCatching {
            val encoded = URLEncoder.encode(q, "UTF-8")
            val urlStr = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=8&language=vi&format=json"
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
            }
            if (conn.responseCode != 200) return@runCatching emptyList()
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val root = JSONObject(body)
            val arr = root.optJSONArray("results") ?: return@runCatching emptyList()
            val out = mutableListOf<WeatherLocationOption>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val name = obj.optString("name")
                val admin1 = obj.optString("admin1")
                val country = obj.optString("country")
                val lat = obj.optDouble("latitude", Double.NaN)
                val lon = obj.optDouble("longitude", Double.NaN)
                if (name.isNotEmpty() && !lat.isNaN() && !lon.isNaN()) {
                    val label = listOf(name, admin1, country)
                        .filter { it.isNotBlank() }
                        .distinct()
                        .joinToString(", ")
                    out.add(WeatherLocationOption(label, lat, lon))
                }
            }
            out
        }.getOrDefault(emptyList())
    }

    private fun parseWeatherJson(
        raw: String,
        locationName: String,
        fetchedAt: Long,
        isFromCache: Boolean
    ): WeatherInfo? = runCatching {
        val root = JSONObject(raw)
        val current = root.getJSONObject("current")
        val temp = current.getDouble("temperature_2m")
        val code = current.optInt("weather_code", 0)
        val wind = current.optDouble("wind_speed_10m", 0.0)
        val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(fetchedAt))
        WeatherInfo(
            locationName = locationName,
            temperatureC = (temp * 10.0).roundToInt() / 10.0,
            weatherCode = code,
            windSpeedKmh = wind,
            updatedTimeText = timeFmt,
            fetchedAtMillis = fetchedAt,
            isFromCache = isFromCache
        )
    }.getOrNull()
}
