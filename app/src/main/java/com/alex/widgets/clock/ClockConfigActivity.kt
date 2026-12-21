package com.alex.widgets.clock

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import android.graphics.Color as AndroidColor
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.alex.widgets.ui.GradientButton as Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.lifecycle.lifecycleScope
import com.alex.widgets.common.ColorPicker
import com.alex.widgets.common.CornerRadiusSection
import com.alex.widgets.common.PhotoBackgroundSection
import com.alex.widgets.common.PhotoStorage
import com.alex.widgets.common.Section
import com.alex.widgets.ui.WidgetsTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/** Tela de ajustes do relógio digital. Abre ao colocar o widget e ao tocar nele. */
class ClockConfigActivity : ComponentActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appWidgetId = intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        // Se a pessoa sair sem salvar na primeira vez, o Android cancela a criação do widget.
        setResult(RESULT_CANCELED, resultIntent())
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        enableEdgeToEdge(SystemBarStyle.dark(AndroidColor.TRANSPARENT), SystemBarStyle.dark(AndroidColor.TRANSPARENT))
        setContent {
            WidgetsTheme {
                Surface(Modifier.fillMaxSize()) {
                    var config by remember { mutableStateOf<ClockConfig?>(null) }
                    LaunchedEffect(Unit) { config = loadConfig() }
                    val current = config
                    if (current == null) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    } else {
                        ClockConfigScreen(
                            config = current,
                            photoPrefix = DigitalClockWidgetReceiver.photoPrefix(appWidgetId),
                            onChange = { config = it },
                            onSave = { save(it) },
                        )
                    }
                }
            }
        }
    }

    private fun resultIntent() = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)

    private suspend fun loadConfig(): ClockConfig {
        val glanceId = runCatching { GlanceAppWidgetManager(this).getGlanceIdBy(appWidgetId) }.getOrNull()
            ?: return ClockConfig()
        val prefs = getAppWidgetState(this, PreferencesGlanceStateDefinition, glanceId)
        return ClockConfig.from(prefs)
    }

    private fun save(config: ClockConfig) {
        lifecycleScope.launch {
            val glanceId = runCatching { GlanceAppWidgetManager(this@ClockConfigActivity).getGlanceIdBy(appWidgetId) }.getOrNull()
            if (glanceId == null) {
                Toast.makeText(this@ClockConfigActivity, "Esse widget não existe mais.", Toast.LENGTH_SHORT).show()
                finish()
                return@launch
            }
            updateAppWidgetState(this@ClockConfigActivity, glanceId) { config.writeTo(it) }
            DigitalClockWidget().update(this@ClockConfigActivity, glanceId)
            withContext(Dispatchers.IO) {
                PhotoStorage.cleanup(this@ClockConfigActivity, DigitalClockWidgetReceiver.photoPrefix(appWidgetId), config.photoPath)
            }
            setResult(RESULT_OK, resultIntent())
            finish()
        }
    }
}

@Composable
private fun ClockConfigScreen(
    config: ClockConfig,
    photoPrefix: String,
    onChange: (ClockConfig) -> Unit,
    onSave: (ClockConfig) -> Unit,
) {
    var loadingPhoto by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text("Relógio digital", style = MaterialTheme.typography.headlineMedium)

        ClockPreview(config)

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

        Section("Cor do texto") {
            ColorPicker(config.textColor) { onChange(config.copy(textColor = it)) }
        }

        Section("Tamanho", config.textSizeSp.roundToInt().toString()) {
            Slider(
                value = config.textSizeSp,
                onValueChange = { onChange(config.copy(textSizeSp = it)) },
                valueRange = 32f..96f,
            )
        }

        Section("Fonte") {
            FontDropdown(selected = config.font, onPick = { onChange(config.copy(font = it)) })
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Mostrar a data", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Switch(checked = config.showDate, onCheckedChange = { onChange(config.copy(showDate = it)) })
        }

        Button(
            onClick = { onSave(config) },
            enabled = !loadingPhoto,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text("Salvar") }
    }
}

/** Botão que mostra a fonte escolhida; ao tocar, abre a lista e fecha depois da escolha. */
@Composable
private fun FontDropdown(selected: ClockFont, onPick: (ClockFont) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(
                "12:34  ${selected.label}",
                fontFamily = selected.family,
                fontWeight = selected.weight,
                fontSize = 18.sp,
                modifier = Modifier.weight(1f),
            )
            Text(if (expanded) "▲" else "▼")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ClockFont.entries.forEach { font ->
                DropdownMenuItem(
                    text = { Text("12:34  ${font.label}", fontFamily = font.family, fontWeight = font.weight, fontSize = 18.sp) },
                    onClick = {
                        onPick(font)
                        expanded = false
                    },
                )
            }
        }
    }
}

/** Mostra como o widget vai ficar, com a hora andando. */
@Composable
private fun ClockPreview(config: ClockConfig) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(1_000)
        }
    }
    val photo = remember(config.photoPath) { PhotoStorage.load(config.photoPath)?.asImageBitmap() }
    val textColor = Color(config.textColor)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(2f)
            .clip(RoundedCornerShape(config.cornerRadius.dp))
            .background(Color(config.backgroundColor)),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null) {
            Image(photo, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = config.dim)))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                now.format(DateTimeFormatter.ofPattern("HH:mm")),
                color = textColor,
                fontSize = config.textSizeSp.sp,
                fontFamily = config.font.family,
                fontWeight = config.font.weight,
            )
            if (config.showDate) {
                Text(
                    now.format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Locale.getDefault())),
                    color = textColor,
                    fontSize = (config.textSizeSp * 0.28f).coerceAtLeast(11f).sp,
                    fontFamily = config.font.family,
                    fontWeight = FontWeight.Normal,
                )
            }
        }
    }
}
