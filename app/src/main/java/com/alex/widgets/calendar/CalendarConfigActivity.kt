package com.alex.widgets.calendar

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.alex.widgets.ui.GradientButton as Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import java.time.LocalDate
import java.time.YearMonth

/** Tela de ajustes do calendário. Abre ao colocar o widget e ao segurar nele. */
class CalendarConfigActivity : ComponentActivity() {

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
                    var config by remember { mutableStateOf<CalendarConfig?>(null) }
                    LaunchedEffect(Unit) { config = load() }
                    val current = config
                    if (current == null) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    } else {
                        CalendarConfigScreen(
                            config = current,
                            photoPrefix = CalendarWidgetReceiver.photoPrefix(appWidgetId),
                            onChange = { config = it },
                            onSave = { save(it) },
                        )
                    }
                }
            }
        }
    }

    private fun resultIntent() = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)

    private suspend fun load(): CalendarConfig {
        val glanceId = runCatching { GlanceAppWidgetManager(this).getGlanceIdBy(appWidgetId) }.getOrNull()
            ?: return CalendarConfig()
        return CalendarConfig.from(getAppWidgetState(this, PreferencesGlanceStateDefinition, glanceId))
    }

    private fun save(config: CalendarConfig) {
        lifecycleScope.launch {
            val glanceId = runCatching { GlanceAppWidgetManager(this@CalendarConfigActivity).getGlanceIdBy(appWidgetId) }.getOrNull()
            if (glanceId == null) {
                Toast.makeText(this@CalendarConfigActivity, "Esse widget não existe mais.", Toast.LENGTH_SHORT).show()
                finish()
                return@launch
            }
            updateAppWidgetState(this@CalendarConfigActivity, glanceId) { config.writeTo(it) }
            CalendarWidget().update(this@CalendarConfigActivity, glanceId)
            MidnightReceiver.schedule(this@CalendarConfigActivity)
            withContext(Dispatchers.IO) {
                PhotoStorage.cleanup(this@CalendarConfigActivity, CalendarWidgetReceiver.photoPrefix(appWidgetId), config.photoPath)
            }
            setResult(RESULT_OK, resultIntent())
            finish()
        }
    }
}

@Composable
private fun CalendarConfigScreen(
    config: CalendarConfig,
    photoPrefix: String,
    onChange: (CalendarConfig) -> Unit,
    onSave: (CalendarConfig) -> Unit,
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
        Text("Calendário", style = MaterialTheme.typography.headlineMedium)

        CalendarPreview(config)

        Toggle("Semana começa na segunda", config.startsOnMonday) { onChange(config.copy(startsOnMonday = it)) }
        Toggle("Mostrar dias de outros meses", config.showOtherMonthDays) { onChange(config.copy(showOtherMonthDays = it)) }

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
            FontDropdown(config.font, "19 Dezembro") { onChange(config.copy(font = it)) }
        }
        Section("Cor do texto") {
            ColorPicker(config.textColor) { onChange(config.copy(textColor = it)) }
        }
        Section("Cor do destaque de hoje") {
            ColorPicker(config.accentColor) { onChange(config.copy(accentColor = it)) }
        }

        Button(
            onClick = { onSave(config) },
            enabled = !loadingPhoto,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text("Salvar") }
    }
}

@Composable
private fun Toggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** Prévia do mês atual, com o mesmo desenho do widget. */
@Composable
private fun CalendarPreview(config: CalendarConfig) = WithFont(config.font) { CalendarPreviewBody(config) }

@Composable
private fun CalendarPreviewBody(config: CalendarConfig) {
    val photo = remember(config.photoPath) { PhotoStorage.load(config.photoPath)?.asImageBitmap() }
    val today = LocalDate.now()
    val month = YearMonth.from(today)
    val weeks = MonthGrid.weeksUsed(month, config.startsOnMonday)
    val cells = MonthGrid.cells(month, config.startsOnMonday)
    val text = Color(config.textColor)
    val faded = text.copy(alpha = 0.35f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.1f)
            .clip(RoundedCornerShape(config.cornerRadius.dp))
            .background(Color(config.backgroundColor)),
    ) {
        if (photo != null) {
            Image(photo, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = config.dim)))
        }
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            Text(
                MonthGrid.title(month),
                color = text, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
            Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                MonthGrid.weekdayInitials(config.startsOnMonday).forEach {
                    Text(it, color = faded, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                }
            }
            for (w in 0 until weeks) {
                Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    for (d in 0 until 7) {
                        val date = cells[w * 7 + d]
                        val inMonth = YearMonth.from(date) == month
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            when {
                                date == today -> Box(
                                    Modifier.size(34.dp).clip(CircleShape).background(Color(config.accentColor)),
                                    contentAlignment = Alignment.Center,
                                ) { Text(date.dayOfMonth.toString(), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
                                inMonth || config.showOtherMonthDays ->
                                    Text(date.dayOfMonth.toString(), color = if (inMonth) text else faded, fontSize = 15.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
