package io.github.pawellazarew.weekendweather

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    private val weather by viewModels<WeatherModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light) {
                WeatherApp(weather)
            }
        }
    }
}

private val Light = lightColorScheme(
    primary = Color(0xFF225B8C), onPrimary = Color.White,
    secondaryContainer = Color(0xFFD9EBFA), onSecondaryContainer = Color(0xFF17304A),
    background = Color(0xFFEEF4FA), onBackground = Color(0xFF17304A),
    surface = Color(0xFFEEF4FA), onSurface = Color(0xFF17304A),
    onSurfaceVariant = Color(0xFF475F76), outline = Color(0xFF697E91), outlineVariant = Color(0xFFD1DFEB)
)
private val Dark = darkColorScheme(
    primary = Color(0xFF8EC5F0), onPrimary = Color(0xFF10283F),
    secondaryContainer = Color(0xFF264964), onSecondaryContainer = Color(0xFFEDF6FF),
    background = Color(0xFF101E2D), onBackground = Color(0xFFEDF6FF),
    surface = Color(0xFF101E2D), onSurface = Color(0xFFEDF6FF),
    onSurfaceVariant = Color(0xFFADBED0), outline = Color(0xFF839BB1), outlineVariant = Color(0xFF405B75)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeatherApp(model: WeatherModel) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = choosing) { choosing = false }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(if (choosing) "Выбор города" else "На выходные") },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    if (choosing) {
                        IconButton(onClick = { choosing = false }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад")
                        }
                    }
                },
                actions = {
                    if (!choosing) {
                        IconButton(onClick = { choosing = true }) {
                            Icon(Icons.Filled.LocationOn, "Выбрать город")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            if (choosing) {
                CityPicker(
                    currentID = if (model.demo) null else model.city.id,
                    select = { model.select(it); choosing = false },
                    showExample = { model.showExample(); choosing = false }
                )
            } else {
                val forecast = model.forecast
                if (forecast == null) {
                    EmptyForecast(model)
                } else {
                    ForecastContent(model, forecast)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ForecastContent(model: WeatherModel, forecast: Forecast) {
    val day = forecast.days[model.day]
    val peak = day.hours.mapNotNull { it.probability }.maxOrNull()

    Column(
        Modifier.widthIn(max = 620.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (model.demo) {
            Text("Пример прогноза", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        }
        WeatherHero(if (model.demo) cities.first().name else model.city.name, day)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf("Суббота", "Воскресенье").forEachIndexed { index, title ->
                SegmentedButton(
                    selected = model.day == index,
                    onClick = { model.day = index },
                    shape = SegmentedButtonDefaults.itemShape(index, 2),
                    label = { Text(title, textAlign = TextAlign.Center) }
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("По часам", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            if (peak != null) {
                Text("Вероятность осадков до $peak%", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        key(day.date) { HourlyRow(day) }
        if (!model.demo) ForecastFooter(model, forecast)
    }
}

@Composable
private fun ForecastFooter(model: WeatherModel, forecast: Forecast) {
    val uriHandler = LocalUriHandler.current
    Column {
        if (model.failed) {
            Text(
                "Связи нет. Показан сохранённый прогноз.",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Обновлено ${updateLabel(forecast.updated)}",
                Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
            if (model.loading) {
                Text("Обновление", style = MaterialTheme.typography.bodySmall)
            } else {
                TextButton(onClick = model::reload) { Text("Обновить") }
            }
        }
        TextButton(onClick = { uriHandler.openUri("https://open-meteo.com/") }) {
            Text("Данные Open-Meteo · CC BY 4.0", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun EmptyForecast(model: WeatherModel) {
    Column(
        Modifier.fillMaxWidth().heightIn(min = 370.dp).padding(34.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
    ) {
        Text(model.city.name, style = MaterialTheme.typography.headlineSmall)
        if (model.failed) {
            Text("Не удалось загрузить прогноз", textAlign = TextAlign.Center)
            Button(onClick = model::reload) { Text("Повторить") }
            TextButton(onClick = model::showExample) { Text("Посмотреть пример") }
        } else {
            CircularProgressIndicator()
            Text("Загружаем прогноз")
        }
    }
}

@Composable
private fun CityPicker(currentID: String?, select: (City) -> Unit, showExample: () -> Unit) {
    var search by rememberSaveable { mutableStateOf("") }
    val matches = cities.filter { it.name.contains(search.trim(), ignoreCase = true) }

    Column(Modifier.widthIn(max = 620.dp).fillMaxWidth().padding(horizontal = 20.dp)) {
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text("Название города") },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
        )
        LazyColumn {
            items(matches, key = { it.id }) { city ->
                TextButton(onClick = { select(city) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(city.name)
                    Spacer(Modifier.weight(1f))
                    if (city.id == currentID) Icon(Icons.Filled.Check, "Выбранный город")
                }
                HorizontalDivider()
            }
            if (matches.isEmpty()) item { Text("Город не найден", Modifier.padding(vertical = 16.dp)) }
            if (search.isBlank()) item {
                TextButton(onClick = showExample, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Посмотреть пример")
                }
            }
        }
    }
}
