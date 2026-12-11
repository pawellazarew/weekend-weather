package io.github.pawellazarew.weekendweather

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant

class WeatherModel(application: Application) : AndroidViewModel(application) {
    private val cache = application.getSharedPreferences("weekendWeather", Context.MODE_PRIVATE)
    private var request: Job? = null

    var city by mutableStateOf(cities.firstOrNull { it.id == cache.getString("city", null) } ?: cities.first())
        private set
    var forecast by mutableStateOf(storedForecast(city))
        private set
    var demo by mutableStateOf(false)
        private set
    var loading by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set
    var day by mutableStateOf(0)

    init {
        reload()
    }

    fun select(next: City) {
        city = next
        cache.edit().putString("city", next.id).apply()
        demo = false
        day = 0
        forecast = storedForecast(next)
        reload()
    }

    fun reload() {
        if (demo) return
        val selected = city
        request?.cancel()
        loading = true
        failed = false
        request = viewModelScope.launch {
            try {
                val (response, result) = withContext(Dispatchers.IO) {
                    val raw = ForecastService.fetch(selected)
                    raw to ForecastService.decode(raw, Instant.now())
                }
                cache.edit()
                    .putString("data.${selected.id}", response)
                    .putLong("updated.${selected.id}", result.updated.toInstant().toEpochMilli())
                    .apply()
                forecast = result
                loading = false
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                loading = false
                failed = true
            }
        }
    }

    fun showExample() {
        request?.cancel()
        demo = true
        loading = false
        failed = false
        forecast = exampleForecast()
        day = 0
    }

    private fun storedForecast(city: City): Forecast? {
        val raw = cache.getString("data.${city.id}", null) ?: return null
        val updated = cache.getLong("updated.${city.id}", 0)
        return runCatching { ForecastService.decode(raw, Instant.ofEpochMilli(updated)) }.getOrNull()
    }
}
