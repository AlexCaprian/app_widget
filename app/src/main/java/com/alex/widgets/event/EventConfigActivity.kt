package com.alex.widgets.event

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import com.alex.widgets.ui.GradientButton as Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.lifecycle.lifecycleScope
import com.alex.widgets.calendar.MidnightReceiver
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
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneOffset

/** Tela de ajustes do "Marcar um dia". Abre ao colocar o widget e ao segurar nele. */
class EventConfigActivity : ComponentActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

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
                    var config by remember { mutableStateOf<EventConfig?>(null) }
                    LaunchedEffect(Unit) { config = load() }
                    val current = config
                    if (current == null) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    } else {
                        EventConfigScreen(
                            config = current,
                            photoPrefix = EventWidgetReceiver.photoPrefix(appWidgetId),
                            onChange = { config = it },
                            onSave = { save(it) },
                        )
                    }
                }
            }
        }
    }

    private fun resultIntent() = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)

    private suspend fun load(): EventConfig {
        val glanceId = runCatching { GlanceAppWidgetManager(this).getGlanceIdBy(appWidgetId) }.getOrNull()
            ?: return EventConfig()
        return EventConfig.from(getAppWidgetState(this, PreferencesGlanceStateDefinition, glanceId))
    }

    private fun save(config: EventConfig) {
        lifecycleScope.launch {
            val glanceId = runCatching { GlanceAppWidgetManager(this@EventConfigActivity).getGlanceIdBy(appWidgetId) }.getOrNull()
            if (glanceId == null) {
                Toast.makeText(this@EventConfigActivity, "Esse widget não existe mais.", Toast.LENGTH_SHORT).show()
                finish()
                return@launch
            }
            updateAppWidgetState(this@EventConfigActivity, glanceId) { config.copy(title = config.title.trim()).writeTo(it) }
            EventWidget().update(this@EventConfigActivity, glanceId)
            MidnightReceiver.schedule(this@EventConfigActivity)
            withContext(Dispatchers.IO) {
                PhotoStorage.cleanup(this@EventConfigActivity, EventWidgetReceiver.photoPrefix(appWidgetId), config.photoPath)
            }
            setResult(RESULT_OK, resultIntent())
            finish()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventConfigScreen(
    config: EventConfig,
    photoPrefix: String,
    onChange: (EventConfig) -> Unit,
    onSave: (EventConfig) -> Unit,
) {
    var loadingPhoto by remember { mutableStateOf(false) }
    var pickingDate by remember { mutableStateOf(false) }
    var pickingTime by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text("Marcar um dia", style = MaterialTheme.typography.headlineMedium)

        EventPreview(config)

        OutlinedTextField(
            value = config.title,
            onValueChange = { onChange(config.copy(title = it.take(40))) },
            label = { Text("O que vai acontecer? (opcional)") },
            placeholder = { Text("Ex.: Viagem, Aniversário…") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Section("Dia", EventFormat.dateLine(config.copy(time = null))) {
            Button(onClick = { pickingDate = true }) { Text("Escolher o dia") }
        }

        Section("Horário", config.time?.let(EventFormat::time)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Mostrar horário", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Switch(
                    checked = config.time != null,
                    onCheckedChange = { on ->
                        if (on) pickingTime = true else onChange(config.copy(time = null))
                    },
                )
            }
            if (config.time != null) {
                OutlinedButton(onClick = { pickingTime = true }) { Text("Mudar horário") }
            }
        }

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
            FontDropdown(config.font, "12 dias") { onChange(config.copy(font = it)) }
        }
        Section("Cor do texto") {
            ColorPicker(config.textColor) { onChange(config.copy(textColor = it)) }
        }
        Section("Cor do número") {
            ColorPicker(config.accentColor) { onChange(config.copy(accentColor = it)) }
        }

        Button(
            onClick = { onSave(config) },
            enabled = !loadingPhoto,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text("Salvar") }
    }

    if (pickingDate) {
        // O DatePicker trabalha com meia-noite em UTC.
        val state = rememberDatePickerState(
            initialSelectedDateMillis = config.date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { pickingDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms ->
                        onChange(config.copy(date = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()))
                    }
                    pickingDate = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickingDate = false }) { Text("Cancelar") } },
        ) { DatePicker(state = state) }
    }

    if (pickingTime) {
        val start = config.time ?: LocalTime.of(12, 0)
        val state = rememberTimePickerState(initialHour = start.hour, initialMinute = start.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickingTime = false },
            title = { Text("Horário") },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    onChange(config.copy(time = LocalTime.of(state.hour, state.minute)))
                    pickingTime = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickingTime = false }) { Text("Cancelar") } },
        )
    }
}

/** Prévia com o mesmo desenho do widget (2x2). */
@Composable
private fun EventPreview(config: EventConfig) = WithFont(config.font) { EventPreviewBody(config) }

@Composable
private fun EventPreviewBody(config: EventConfig) {
    val photo = remember(config.photoPath) { PhotoStorage.load(config.photoPath)?.asImageBitmap() }
    val texts = EventFormat.texts(config)
    val text = Color(config.textColor)
    val faded = text.copy(alpha = 0.75f)

    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
    Box(
        modifier = Modifier
            .fillMaxWidth(0.6f)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(config.cornerRadius.dp))
            .background(Color(config.backgroundColor)),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null) {
            Image(photo, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = config.dim)))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(10.dp)) {
            if (config.title.isNotBlank()) {
                Text(config.title, color = text, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1, textAlign = TextAlign.Center)
            }
            if (!texts.isWord) Text("faltam", color = faded, fontSize = 13.sp)
            Text(
                texts.big, color = Color(config.accentColor), fontWeight = FontWeight.Bold, maxLines = 1,
                fontSize = if (texts.isWord) 34.sp else 56.sp,
            )
            texts.unit?.let { Text(it, color = text, fontSize = 16.sp) }
            Text(texts.footer, color = faded, fontSize = 13.sp, maxLines = 1, textAlign = TextAlign.Center)
        }
    }
    }
}
