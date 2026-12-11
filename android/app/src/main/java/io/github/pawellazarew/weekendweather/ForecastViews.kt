package io.github.pawellazarew.weekendweather

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun WeatherHero(city: String, day: Day) {
    val now = day.midday
    val values = day.hours.mapNotNull { it.temperature }
    val dark = isSystemInDarkTheme()
    val colors = if (dark) listOf(Color(0xFF203D5B), Color(0xFF172C41))
        else listOf(Color(0xFFD4E8FA), Color(0xFFF5FAFF))
    val showArtwork = LocalDensity.current.fontScale < 1.4f

    Box(
        Modifier.fillMaxWidth().heightIn(min = 222.dp).clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(colors)).padding(horizontal = 20.dp, vertical = 19.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (showArtwork) {
            WeatherArt(now?.condition, Modifier.align(Alignment.TopEnd).padding(top = 6.dp).size(145.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(city, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(dateLabel(day.date), style = MaterialTheme.typography.bodyMedium)
            Text(degrees(now?.temperature), style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
            Text(now?.condition?.label ?: "Прогноз недоступен", fontWeight = FontWeight.SemiBold)
            Text("От ${degrees(values.minOrNull())} до ${degrees(values.maxOrNull())}", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun WeatherArt(condition: Condition?, modifier: Modifier) {
    val wet = condition in listOf(Condition.Rain, Condition.Snow, Condition.Storm)
    Canvas(modifier) {
        val width = size.width
        val center = Offset(width * 0.53f, size.height * 0.48f)
        drawCircle(Color.White.copy(alpha = 0.65f), radius = width * 0.43f, center = center, style = Stroke(1.5.dp.toPx()))
        drawCircle(Color.White.copy(alpha = 0.38f), radius = width * 0.48f, center = center, style = Stroke(1.dp.toPx()))
        drawCircle(
            color = if (condition == Condition.Clear || condition == Condition.PartlyCloudy) Color(0xFFFFD58D)
                else Color(0xFFA8CAE6),
            radius = width * 0.23f,
            center = if (condition == Condition.Clear) center else Offset(width * 0.66f, width * 0.34f)
        )
        if (condition != Condition.Clear) {
            val cloud = Color(0xFFF2F8FF)
            drawCircle(cloud, width * 0.17f, Offset(width * 0.28f, width * 0.62f))
            drawCircle(cloud, width * 0.21f, Offset(width * 0.46f, width * 0.52f))
            drawCircle(cloud, width * 0.16f, Offset(width * 0.66f, width * 0.63f))
            drawRoundRect(
                cloud, Offset(width * 0.12f, width * 0.59f),
                size = Size(width * 0.70f, width * 0.22f),
                cornerRadius = CornerRadius(width * 0.11f)
            )
        }
        if (wet) {
            repeat(3) { index ->
                val x = width * (0.32f + index * 0.14f)
                drawLine(Color(0xFF679DC8), Offset(x, width * 0.86f), Offset(x - width * 0.04f, width * 0.93f), 3.dp.toPx())
            }
        }
    }
}

@Composable
fun HourlyRow(day: Day) {
    val dark = isSystemInDarkTheme()
    val first = day.hours.indexOfFirst { it.time.hour >= 8 }.coerceAtLeast(0)
    val state = rememberLazyListState(first)
    LazyRow(
        state = state,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(if (dark) Color(0xFF1C3349) else Color.White),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        items(day.hours, key = { it.time.toInstant().epochSecond }) { item ->
            val time = hourLabel(item.time)
            val temperature = degrees(item.temperature)
            val probability = item.probability?.let { "$it%" } ?: "—"
            val spoken = item.probability?.let { "осадки $it процентов" } ?: "вероятность осадков неизвестна"
            Column(
                Modifier.widthIn(min = 58.dp).padding(horizontal = 6.dp)
                    .clearAndSetSemantics { contentDescription = "$time, ${item.condition.label}, $temperature, $spoken" },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(time, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    item.condition.glyph,
                    style = MaterialTheme.typography.titleLarge,
                    color = if (item.condition in listOf(Condition.Clear, Condition.PartlyCloudy)) {
                        if (dark) Color(0xFFFFC668) else Color(0xFFA65C12)
                    } else MaterialTheme.colorScheme.primary
                )
                Text(temperature, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(probability, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
