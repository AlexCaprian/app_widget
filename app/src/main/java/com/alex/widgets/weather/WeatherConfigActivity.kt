package com.alex.widgets.weather

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import com.alex.widgets.ui.GradientButton as Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.lifecycle.lifecycleScope
import com.alex.widgets.common.ColorPicker
import com.alex.widgets.common.FontDropdown
import com.alex.widgets.common.WithFont
import com.alex.widgets.common.CornerRadiusSection
import com.alex.widgets.common.PhotoBackgroundSection
import com.alex.widgets.common.PhotoStorage
import com.alex.widgets.common.Section
import com.alex.widgets.ui.WidgetsTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** Tela de ajustes do clima. Abre ao colocar o widget e ao tocar nele. */
class WeatherConfigActivity : ComponentActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var saving by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appWidgetId = intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        setResult(RESULT_CANCELED, resultIntent())
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        enableEdgeToEdge(SystemBarStyle.dark(AndroidColor.TRANSPARENT), SystemBarStyle.dark(AndroidColor.TRANSPARENT))
        setContent {
            WidgetsTheme {
                Surface(Modifier.fillMaxSize()) {
                    var config by remember { mutableStateOf<WeatherConfig?>(null) }
                    var weather by remember { mutableStateOf<WeatherNow?>(null) }
                    LaunchedEffect(Unit) {
                        val (c, w) = load()
                        config = c
                        weather = w
                    }
                    val current = config
                    if (current == null) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    } else {
                        WeatherConfigScreen(
                            config = current,
                            weather = weather,
                            saving = saving,
                            photoPrefix = WeatherWidgetReceiver.photoPrefix(appWidgetId),
                            onChange = { new ->
                                if (new.city != current.city) weather = null
                                config = new
                            },
                            onWeatherLoaded = { weather = it },
                            onSave = { save(it, weather) },
                        )
                    }
                }
            }
        }
    }

    private fun resultIntent() = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)

    private suspend fun load(): Pair<WeatherConfig, WeatherNow?> {
        val glanceId = runCatching { GlanceAppWidgetManager(this).getGlanceIdBy(appWidgetId) }.getOrNull()
            ?: return WeatherConfig() to null
        val prefs = getAppWidgetState(this, PreferencesGlanceStateDefinition, glanceId)
        return WeatherConfig.from(prefs) to WeatherConfig.weatherFrom(prefs)
    }

    private fun save(config: WeatherConfig, weather: WeatherNow?) {
        if (config.city == null) {
            Toast.makeText(this, "Escolha uma cidade primeiro.", Toast.LENGTH_SHORT).show()
            return
        }
        saving = true
        lifecycleScope.launch {
            val glanceId = runCatching { GlanceAppWidgetManager(this@WeatherConfigActivity).getGlanceIdBy(appWidgetId) }.getOrNull()
            if (glanceId == null) {
                Toast.makeText(this@WeatherConfigActivity, "Esse widget não existe mais.", Toast.LENGTH_SHORT).show()
                finish()
                return@launch
            }
            // Usa o clima que a prévia já buscou; se não tiver, busca agora.
            val fresh = weather ?: runCatching { WeatherApi.fetch(config.city.latitude, config.city.longitude) }.getOrNull()
            updateAppWidgetState(this@WeatherConfigActivity, glanceId) {
                config.writeTo(it)
                WeatherConfig.writeWeather(it, fresh)
            }
            WeatherWidget().update(this@WeatherConfigActivity, glanceId)
            WeatherUpdateWorker.schedule(this@WeatherConfigActivity)
            withContext(Dispatchers.IO) {
                PhotoStorage.cleanup(this@WeatherConfigActivity, WeatherWidgetReceiver.photoPrefix(appWidgetId), config.photoPath)
            }
            if (fresh == null) {
                Toast.makeText(this@WeatherConfigActivity, "Sem internet agora. O clima aparece quando a conexão voltar.", Toast.LENGTH_LONG).show()
            }
            setResult(RESULT_OK, resultIntent())
            finish()
        }
    }
}

@Composable
private fun WeatherConfigScreen(
    config: WeatherConfig,
    weather: WeatherNow?,
    saving: Boolean,
    photoPrefix: String,
    onChange: (WeatherConfig) -> Unit,
    onWeatherLoaded: (WeatherNow?) -> Unit,
    onSave: (WeatherConfig) -> Unit,
) {
    var loadingPhoto by remember { mutableStateOf(false) }

    // Busca o clima da cidade escolhida para mostrar na prévia.
    LaunchedEffect(config.city) {
        val city = config.city ?: return@LaunchedEffect
        if (weather == null) {
            onWeatherLoaded(runCatching { WeatherApi.fetch(city.latitude, city.longitude) }.getOrNull())
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text("Clima", style = MaterialTheme.typography.headlineMedium)

        WeatherPreview(config, weather)

        CitySearch(selected = config.city, onPick = { onChange(config.copy(city = it)) })

        PhotoBackgroundSection(
            photoPath = config.photoPath,
            dim = config.dim,
            photoPrefix = photoPrefix,
            loading = loadingPhoto,
            onLoading = { loadingPhoto = it },
            onPhotoChange = { onChange(config.copy(photoPath = it)) },
            onDimChange = { onChange(config.copy(dim = it)) },
        )

        CornerRadiusSection(config.cornerRadius) { onChange(config.copy(cornerRadius = it)) }

        if (config.photoPath == null) {
            Section("Cor de fundo") {
                ColorPicker(config.backgroundColor) { onChange(config.copy(backgroundColor = it)) }
            }
        }

        Section("Fonte") {
            FontDropdown(config.font, "30° Teresina") { onChange(config.copy(font = it)) }
        }
        Section("Cor do texto") {
            ColorPicker(config.textColor) { onChange(config.copy(textColor = it)) }
        }

        Button(
            onClick = { onSave(config) },
            enabled = !loadingPhoto && !saving && config.city != null,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            if (saving) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp) else Text("Salvar")
        }
    }
}

@Composable
private fun CitySearch(selected: City?, onPick: (City) -> Unit) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<City>?>(null) }
    var searching by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun search() {
        if (query.isBlank()) return
        searching = true
        error = null
        scope.launch {
            val found = runCatching { WeatherApi.searchCities(query) }
            searching = false
            found.onSuccess {
                results = it
                if (it.isEmpty()) error = "Nenhuma cidade encontrada."
            }.onFailure { error = "Não consegui buscar. Confira a internet." }
        }
    }

    Section("Cidade") {
        if (selected != null) {
            Text("${selected.name} — ${selected.detail}", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text(if (selected == null) "Digite o nome da cidade" else "Trocar cidade") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { search() }),
                modifier = Modifier.weight(1f),
            )
            Button(onClick = { search() }, enabled = !searching) { Text("Buscar") }
        }
        if (searching) CircularProgressIndicator(Modifier.size(24.dp))
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        results?.forEach { city ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .clickable {
                        onPick(city)
                        results = null
                        query = ""
                    }
                    .padding(vertical = 10.dp),
            ) {
                Text(city.name, style = MaterialTheme.typography.bodyLarge)
                Text(city.detail, style = MaterialTheme.typography.bodySmall)
            }
            HorizontalDivider()
        }
    }
}

/** Mostra como o widget vai ficar, com o clima de verdade da cidade escolhida. */
@Composable
private fun WeatherPreview(config: WeatherConfig, weather: WeatherNow?) = WithFont(config.font) { WeatherPreviewBody(config, weather) }

@Composable
private fun WeatherPreviewBody(config: WeatherConfig, weather: WeatherNow?) {
    val photo = remember(config.photoPath) { PhotoStorage.load(config.photoPath)?.asImageBitmap() }
    val textColor = Color(config.textColor)
    Box(
        modifier = Modifier
            .fillMaxWidth(0.6f)
            .aspectRatio(1.2f)
            .clip(RoundedCornerShape(config.cornerRadius.dp))
            .background(Color(config.backgroundColor)),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null) {
            Image(photo, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = config.dim)))
        }
        val city = config.city
        when {
            city == null -> Text("Escolha uma cidade", color = textColor)
            weather == null -> Text("${city.name}\nCarregando…", color = textColor)
            else -> {
                val (description, emoji) = WeatherApi.describe(weather.code, weather.isDay)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(city.name, color = textColor, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(emoji, fontSize = 34.sp)
                        Text(" ${weather.temperature.roundToInt()}°", color = textColor, fontSize = 44.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(description, color = textColor, fontSize = 14.sp)
                    Text("Máx ${weather.max.roundToInt()}°  ·  Mín ${weather.min.roundToInt()}°", color = textColor, fontSize = 14.sp)
                }
            }
        }
    }
}
