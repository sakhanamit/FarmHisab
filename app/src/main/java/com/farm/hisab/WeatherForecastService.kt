package com.farm.hisab

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import org.json.JSONObject
import java.net.URL
import java.util.Calendar
import javax.net.ssl.HttpsURLConnection

object WeatherForecastService {
    private const val PREFS_NAME = "farmhisab_weather_cache"
    private const val KEY_RAIN_MM = "rain_mm"
    private const val KEY_MIN_TEMP = "min_temp"
    private const val KEY_MAX_TEMP = "max_temp"
    private const val KEY_SOURCE = "source"
    private const val KEY_FETCHED_AT = "fetched_at"
    private const val CACHE_TTL_MS = 3 * 60 * 60 * 1000L // 3 hours

    fun getCachedForecast(context: Context): LocalWeatherForecast? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val fetchedAt = prefs.getLong(KEY_FETCHED_AT, 0L)
        if (fetchedAt <= 0L) return null
        val rainMm = prefs.getFloat(KEY_RAIN_MM, 0f).toDouble()
        val minTemp = prefs.getFloat(KEY_MIN_TEMP, 20f).toDouble()
        val maxTemp = prefs.getFloat(KEY_MAX_TEMP, 30f).toDouble()
        val source = prefs.getString(KEY_SOURCE, "CACHE") ?: "CACHE"
        return LocalWeatherForecast(
            rainExpected = rainMm >= 5.0,
            rainMm = rainMm,
            minTempC = minTemp,
            maxTempC = maxTemp,
            frostRisk = minTemp <= 4.0,
            source = source
        )
    }

    fun fetchLocalForecast(context: Context, forceRefresh: Boolean = false): LocalWeatherForecast {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val fetchedAt = prefs.getLong(KEY_FETCHED_AT, 0L)
        if (!forceRefresh && System.currentTimeMillis() - fetchedAt < CACHE_TTL_MS) {
            getCachedForecast(context)?.let { return it }
        }

        val location = getLastKnownLocationIfPermitted(context)
        if (location != null) {
            val remote = fetchFromOpenMeteo(location.latitude, location.longitude)
            if (remote != null) {
                saveCache(context, remote)
                return remote
            }
        }

        return getCachedForecast(context) ?: seasonalFallback()
    }

    @SuppressLint("MissingPermission")
    private fun getLastKnownLocationIfPermitted(context: Context): Location? {
        if (!FarmBookPrefs.isLocationAdvisoriesEnabled(context)) return null
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return null

        return try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
            val providers = listOf(
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER,
                LocationManager.GPS_PROVIDER
            )
            providers.mapNotNull { provider ->
                runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
            }.maxByOrNull { it.time }
        } catch (_: Exception) {
            null
        }
    }

    internal fun fetchFromOpenMeteo(lat: Double, lon: Double): LocalWeatherForecast? {
        var conn: HttpsURLConnection? = null
        return try {
            val url = URL(
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                    "&daily=temperature_2m_min,temperature_2m_max,precipitation_sum" +
                    "&forecast_days=2&timezone=auto"
            )
            conn = (url.openConnection() as HttpsURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                requestMethod = "GET"
            }
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            parseOpenMeteoJson(body)
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun extractDoubleArray(jsonText: String, key: String): List<Double> {
        val regex = Regex(""""$key"\s*:\s*\[([^\]]*)\]""")
        val match = regex.find(jsonText) ?: return emptyList()
        return match.groupValues[1]
            .split(",")
            .mapNotNull { it.trim().toDoubleOrNull() }
    }

    internal fun parseOpenMeteoJson(jsonText: String): LocalWeatherForecast? {
        return try {
            val minArr = extractDoubleArray(jsonText, "temperature_2m_min")
            val maxArr = extractDoubleArray(jsonText, "temperature_2m_max")
            val rainArr = extractDoubleArray(jsonText, "precipitation_sum")
            if (minArr.isEmpty() || rainArr.isEmpty()) return null

            val count = minOf(minArr.size, maxArr.size.coerceAtLeast(1), rainArr.size, 2)
            val minTemp = minArr.take(count).minOrNull() ?: 18.0
            val maxTemp = maxArr.take(count).maxOrNull() ?: 28.0
            val maxRain = rainArr.take(count).maxOrNull() ?: 0.0

            LocalWeatherForecast(
                rainExpected = maxRain >= 5.0,
                rainMm = maxRain,
                minTempC = minTemp,
                maxTempC = maxTemp,
                frostRisk = minTemp <= 4.0,
                source = "OPEN_METEO"
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun saveCache(context: Context, forecast: LocalWeatherForecast) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_RAIN_MM, forecast.rainMm.toFloat())
            .putFloat(KEY_MIN_TEMP, forecast.minTempC.toFloat())
            .putFloat(KEY_MAX_TEMP, forecast.maxTempC.toFloat())
            .putString(KEY_SOURCE, forecast.source)
            .putLong(KEY_FETCHED_AT, System.currentTimeMillis())
            .apply()
    }

    fun seasonalFallback(monthZeroBased: Int = Calendar.getInstance().get(Calendar.MONTH)): LocalWeatherForecast {
        return when (monthZeroBased) {
            Calendar.JUNE, Calendar.JULY, Calendar.AUGUST, Calendar.SEPTEMBER ->
                LocalWeatherForecast(
                    rainExpected = false,
                    rainMm = 0.0,
                    minTempC = 24.0,
                    maxTempC = 33.0,
                    frostRisk = false,
                    source = "SEASONAL_MONSOON"
                )
            Calendar.DECEMBER, Calendar.JANUARY, Calendar.FEBRUARY ->
                LocalWeatherForecast(
                    rainExpected = false,
                    rainMm = 0.0,
                    minTempC = 6.0,
                    maxTempC = 19.0,
                    frostRisk = false,
                    source = "SEASONAL_WINTER"
                )
            else ->
                LocalWeatherForecast(
                    rainExpected = false,
                    rainMm = 0.0,
                    minTempC = 20.0,
                    maxTempC = 36.0,
                    frostRisk = false,
                    source = "SEASONAL_DEFAULT"
                )
        }
    }
}
