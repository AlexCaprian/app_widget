package com.alex.widgets.analog

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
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
import com.alex.widgets.ui.GradientButton as Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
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
import java.time.LocalTime
import kotlin.math.cos
import kotlin.math.sin

/** Tela de ajustes do relógio analógico. Abre ao colocar o widget e ao tocar nele. */
class AnalogConfigActivity : ComponentActivity() {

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
                    var config by remember { mutableStateOf<AnalogConfig?>(null) }
                    LaunchedEffect(Unit) { config = load() }
                    val current = config
                    if (current == null) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    } else {
                        AnalogConfigScreen(
                            config = current,
                            photoPrefix = AnalogClockWidgetReceiver.photoPrefix(appWidgetId),
                            onChange = { config = it },
                            onSave = { save(it) },
                        )
                    }
                }
            }
        }
    }

    private fun resultIntent() = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)

    private suspend fun load(): AnalogConfig {
        val glanceId = runCatching { GlanceAppWidgetManager(this).getGlanceIdBy(appWidgetId) }.getOrNull()
            ?: return AnalogConfig()
        return AnalogConfig.from(getAppWidgetState(this, PreferencesGlanceStateDefinition, glanceId))
    }

    private fun save(config: AnalogConfig) {
        lifecycleScope.launch {
            val glanceId = runCatching { GlanceAppWidgetManager(this@AnalogConfigActivity).getGlanceIdBy(appWidgetId) }.getOrNull()
            if (glanceId == null) {
                Toast.makeText(this@AnalogConfigActivity, "Esse widget não existe mais.", Toast.LENGTH_SHORT).show()
                finish()
                return@launch
            }
            updateAppWidgetState(this@AnalogConfigActivity, glanceId) { config.writeTo(it) }
            AnalogClockWidget().update(this@AnalogConfigActivity, glanceId)
            withContext(Dispatchers.IO) {
                PhotoStorage.cleanup(this@AnalogConfigActivity, AnalogClockWidgetReceiver.photoPrefix(appWidgetId), config.photoPath)
            }
            setResult(RESULT_OK, resultIntent())
            finish()
        }
    }
}

@Composable
private fun AnalogConfigScreen(
    config: AnalogConfig,
    photoPrefix: String,
    onChange: (AnalogConfig) -> Unit,
    onSave: (AnalogConfig) -> Unit,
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
        Text("Relógio analógico", style = MaterialTheme.typography.headlineMedium)

        AnalogPreview(config)

        Section("Mostrador") {
            DialDropdown(config.dial) { onChange(config.copy(dial = it)) }
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Ponteiro dos segundos", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Switch(checked = config.showSeconds, onCheckedChange = { onChange(config.copy(showSeconds = it)) })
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

        Section("Cor do mostrador e dos ponteiros") {
            ColorPicker(config.handColor) { onChange(config.copy(handColor = it)) }
        }

        if (config.showSeconds) {
            Section("Cor do ponteiro dos segundos") {
                ColorPicker(config.secondColor) { onChange(config.copy(secondColor = it)) }
            }
        }

        Button(
            onClick = { onSave(config) },
            enabled = !loadingPhoto,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text("Salvar") }
    }
}

@Composable
private fun DialDropdown(selected: DialStyle, onPick: (DialStyle) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(selected.label, modifier = Modifier.weight(1f))
            Text(if (expanded) "▲" else "▼")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DialStyle.entries.forEach { style ->
                DropdownMenuItem(
                    text = { Text(style.label) },
                    onClick = {
                        onPick(style)
                        expanded = false
                    },
                )
            }
        }
    }
}

/** Prévia com os ponteiros andando, desenhada com a mesma geometria dos vetores do widget. */
@Composable
private fun AnalogPreview(config: AnalogConfig) {
    var now by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalTime.now()
            delay(1_000)
        }
    }
    val photo = remember(config.photoPath) { PhotoStorage.load(config.photoPath)?.asImageBitmap() }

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
        Canvas(Modifier.fillMaxSize().padding(8.dp)) {
            val u = size.minDimension / 200f // 1 unidade do vetor (viewport 200x200)
            val hands = Color(config.handColor)
            drawDial(config.dial, hands, u)
            val minutes = now.minute + now.second / 60f
            val hours = (now.hour % 12) + minutes / 60f
            drawHand(hours * 30f, from = 10f, to = 48f, width = 8f, color = hands, u = u)
            drawHand(minutes * 6f, from = 12f, to = 74f, width = 5f, color = hands, u = u)
            drawCircle(hands, radius = 7f * u, center = center)
            if (config.showSeconds) {
                val sec = Color(config.secondColor)
                drawHand(now.second * 6f, from = 20f, to = 80f, width = 2f, color = sec, u = u)
                drawCircle(sec, radius = 4f * u, center = center)
            }
        }
    }
}

/** [from] = quanto o ponteiro passa para trás do centro; [to] = comprimento até a ponta. */
private fun DrawScope.drawHand(degrees: Float, from: Float, to: Float, width: Float, color: Color, u: Float) {
    rotate(degrees, center) {
        drawLine(
            color,
            start = Offset(center.x, center.y + from * u),
            end = Offset(center.x, center.y - to * u),
            strokeWidth = width * u,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawDial(style: DialStyle, color: Color, u: Float) {
    fun point(r: Float, i: Int): Offset {
        val a = Math.toRadians(i * 30.0)
        return Offset(center.x + r * u * sin(a).toFloat(), center.y - r * u * cos(a).toFloat())
    }
    fun tick(i: Int, r1: Float, r2: Float, w: Float) =
        drawLine(color, point(r1, i), point(r2, i), strokeWidth = w * u, cap = StrokeCap.Round)

    when (style) {
        DialStyle.TRACOS -> {
            drawCircle(color, radius = 95f * u, center = center, style = Stroke(3f * u))
            for (i in 0 until 12) if (i % 3 == 0) tick(i, 86f, 70f, 6f) else tick(i, 86f, 78f, 3f)
        }
        DialStyle.PONTOS -> for (i in 0 until 12) drawCircle(color, radius = (if (i % 3 == 0) 6f else 3.5f) * u, center = point(84f, i))
        DialStyle.LIMPO -> for (i in 0 until 12 step 3) tick(i, 88f, 72f, 6f)
        DialStyle.VAZIO -> Unit
    }
}
