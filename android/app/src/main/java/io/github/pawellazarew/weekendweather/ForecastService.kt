package io.github.pawellazarew.weekendweather

import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.ZoneId

object ForecastService {
    fun fetch(city: City): String {
        val uri = Uri.Builder()
            .scheme("https")
            .authority("api.open-meteo.com")
            .path("/v1/forecast")
            .appendQueryParameter("latitude", city.latitude.toString())
            .appendQueryParameter("longitude", city.longitude.toString())
            .appendQueryParameter("timezone", "auto")
            .appendQueryParameter("timeformat", "unixtime")
            .appendQueryParameter("forecast_days", "8")
            .appendQueryParameter("past_days", "1")
            .appendQueryParameter("hourly", "temperature_2m,precipitation_probability,weather_code")
            .build()

        val connection = URL(uri.toString()).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = 12_000
            connection.readTimeout = 12_000
            if (connection.responseCode != HttpURLConnection.HTTP_OK) throw IOException("Forecast request failed")
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    fun decode(raw: String, updated: Instant): Forecast {
        val response = JSONObject(raw)
        val zone = ZoneId.of(response.getString("timezone"))
        val localUpdated = updated.atZone(zone)
        val saturday = weekend(localUpdated)
        val hourly = response.getJSONObject("hourly")
        val times = hourly.getJSONArray("time")
        val temperatures = hourly.getJSONArray("temperature_2m")
        val probabilities = hourly.getJSONArray("precipitation_probability")
        val codes = hourly.getJSONArray("weather_code")
        require(listOf(temperatures, probabilities, codes).all { it.length() == times.length() })
        val hours = List(times.length()) { index ->
            Hour(
                time = Instant.ofEpochSecond(times.getLong(index)).atZone(zone),
                temperature = if (temperatures.isNull(index)) null else temperatures.getDouble(index),
                probability = probabilities.intOrNull(index),
                code = codes.intOrNull(index)
            )
        }.groupBy { it.time.toLocalDate() }
        return Forecast(localUpdated, List(2) { index ->
            val date = saturday.plusDays(index.toLong())
            Day(date, hours[date] ?: throw IOException("Missing forecast day"))
        })
    }
}

private fun JSONArray.intOrNull(index: Int): Int? = if (isNull(index)) null else getInt(index)
