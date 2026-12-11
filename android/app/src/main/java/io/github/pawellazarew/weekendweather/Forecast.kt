package io.github.pawellazarew.weekendweather

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

data class City(val id: String, val name: String, val latitude: Double, val longitude: Double)

val cities = listOf(
    City("kazan", "Казань", 55.79, 49.12),
    City("moscow", "Москва", 55.75, 37.62),
    City("petersburg", "Санкт-Петербург", 59.94, 30.31),
    City("nizhny", "Нижний Новгород", 56.33, 44.00),
    City("ekaterinburg", "Екатеринбург", 56.84, 60.61),
    City("sochi", "Сочи", 43.60, 39.73),
    City("novosibirsk", "Новосибирск", 55.04, 82.92),
    City("vladivostok", "Владивосток", 43.12, 131.89)
)

data class Hour(val time: ZonedDateTime, val temperature: Double?, val probability: Int?, val code: Int?) {
    val condition: Condition
        get() = when (code) {
            0 -> Condition.Clear
            1, 2 -> Condition.PartlyCloudy
            3 -> Condition.Cloudy
            45, 48 -> Condition.Fog
            in 71..77, 85, 86 -> Condition.Snow
            in 95..99 -> Condition.Storm
            in 51..69, in 80..82 -> Condition.Rain
            else -> Condition.Unknown
        }
}

enum class Condition(val label: String, val glyph: String) {
    Clear("Ясно", "☀"),
    PartlyCloudy("Переменная облачность", "🌤"),
    Cloudy("Пасмурно", "☁"),
    Fog("Туман", "≋"),
    Snow("Снег", "❄"),
    Storm("Гроза", "ϟ"),
    Rain("Дождь", "☂"),
    Unknown("Условия неизвестны", "–")
}

data class Day(val date: LocalDate, val hours: List<Hour>) {
    val midday: Hour? get() = hours.filter { it.temperature != null }.minByOrNull { abs(it.time.hour - 12) }
}

data class Forecast(val updated: ZonedDateTime, val days: List<Day>)

private val russian = Locale.forLanguageTag("ru-RU")
private val dateFormat = DateTimeFormatter.ofPattern("d MMMM", russian)
private val hourFormat = DateTimeFormatter.ofPattern("HH:mm")
private val updatedFormat = DateTimeFormatter.ofPattern("d MMM, HH:mm", russian)
fun dateLabel(date: LocalDate): String = dateFormat.format(date)
fun hourLabel(time: ZonedDateTime): String = hourFormat.format(time)
fun updateLabel(time: ZonedDateTime): String = updatedFormat.format(time)
fun degrees(temperature: Double?): String = temperature?.let { "${it.roundToInt()}°".replace('-', '−') } ?: "—"

fun weekend(now: ZonedDateTime): LocalDate {
    val weekday = now.dayOfWeek.value
    val offset = if (now.dayOfWeek == DayOfWeek.SUNDAY) -1 else DayOfWeek.SATURDAY.value - weekday
    return now.toLocalDate().plusDays(offset.toLong())
}

fun exampleForecast(): Forecast {
    val now = Instant.now().atZone(ZoneId.of("Europe/Moscow"))
    val saturday = weekend(now)
    return Forecast(now, List(2) { index ->
        val date = saturday.plusDays(index.toLong())
        Day(date, List(24) { hour ->
            val amplitude = maxOf(0, 7 - abs(hour - 14))
            val precipitation = when (hour) {
                in 15..19 -> 76
                in 0..7 -> 12
                else -> 22
            }
            val code = when (hour) {
                in 15..19 -> 73
                in 0..7 -> 3
                else -> 2
            }
            Hour(date.atTime(hour, 0).atZone(now.zone), (-9 + amplitude - index * 2).toDouble(), maxOf(0, precipitation - index * 14), code)
        })
    })
}
