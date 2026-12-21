package com.alex.widgets.gospel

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.style.TextOverflow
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
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Tela de ajustes do Evangelho do dia. Abre ao colocar o widget e ao segurar nele. */
class GospelConfigActivity : ComponentActivity() {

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
                    var config by remember { mutableStateOf<GospelConfig?>(null) }
                    var gospel by remember { mutableStateOf<Gospel?>(null) }
                    LaunchedEffect(Unit) {
                        val (c, g) = load()
                        config = c
                        gospel = g
                        // Para a prévia mostrar o Evangelho de hoje de verdade.
                        if (g?.date != LocalDate.now().toString()) {
                            fetchWithTimeout()?.let { gospel = it }
                        }
                    }
                    val current = config
                    if (current == null) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    } else {
                        GospelConfigScreen(
                            config = current,
                            gospel = gospel,
                            saving = saving,
                            photoPrefix = GospelWidgetReceiver.photoPrefix(appWidgetId),
                            onChange = { config = it },
                            onSave = { save(it, gospel) },
                        )
                    }
                }
            }
        }
    }

    /** Busca o Evangelho, mas desiste depois de 20 s: a tela nunca fica presa em "Salvando…". */
    private suspend fun fetchWithTimeout(): Gospel? = coroutineScope {
        val job = async(Dispatchers.IO) { runCatching { GospelApi.fetch() }.getOrNull() }
        withTimeoutOrNull(20_000) { job.await() }.also { if (it == null) job.cancel() }
    }

    private fun resultIntent() = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)

    private suspend fun load(): Pair<GospelConfig, Gospel?> {
        val glanceId = runCatching { GlanceAppWidgetManager(this).getGlanceIdBy(appWidgetId) }.getOrNull()
            ?: return GospelConfig() to null
        val prefs = getAppWidgetState(this, PreferencesGlanceStateDefinition, glanceId)
        return GospelConfig.from(prefs) to GospelConfig.readGospel(prefs)
    }

    private fun save(config: GospelConfig, gospel: Gospel?) {
        saving = true
        lifecycleScope.launch {
            val glanceId = runCatching { GlanceAppWidgetManager(this@GospelConfigActivity).getGlanceIdBy(appWidgetId) }.getOrNull()
            if (glanceId == null) {
                Toast.makeText(this@GospelConfigActivity, "Esse widget não existe mais.", Toast.LENGTH_SHORT).show()
                finish()
                return@launch
            }
            val today = LocalDate.now().toString()
            val fresh = gospel?.takeIf { it.date == today }
                ?: fetchWithTimeout()
                ?: gospel
            updateAppWidgetState(this@GospelConfigActivity, glanceId) {
                config.writeTo(it)
                GospelConfig.writeGospel(it, fresh)
            }
            GospelWidget().update(this@GospelConfigActivity, glanceId)
            GospelUpdateWorker.schedule(this@GospelConfigActivity)
            withContext(Dispatchers.IO) {
                PhotoStorage.cleanup(this@GospelConfigActivity, GospelWidgetReceiver.photoPrefix(appWidgetId), config.photoPath)
            }
            if (fresh == null) {
                Toast.makeText(this@GospelConfigActivity, "Sem internet agora. O Evangelho aparece quando a conexão voltar.", Toast.LENGTH_LONG).show()
            }
            setResult(RESULT_OK, resultIntent())
            finish()
        }
    }
}

@Composable
private fun GospelConfigScreen(
    config: GospelConfig,
    gospel: Gospel?,
    saving: Boolean,
    photoPrefix: String,
    onChange: (GospelConfig) -> Unit,
    onSave: (GospelConfig) -> Unit,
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
        Text("Evangelho do dia", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Fonte: Liturgia Diária da Canção Nova. Tocar no widget abre o Evangelho completo no site.",
            style = MaterialTheme.typography.bodyMedium,
        )

        GospelPreview(config, gospel)

        Toggle("Mostrar o começo do texto", config.showText) { onChange(config.copy(showText = it)) }
        Toggle("Faixa com a cor litúrgica", config.showLiturgicalColor) { onChange(config.copy(showLiturgicalColor = it)) }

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
            FontDropdown(config.font, "Lucas 1,5-25") { onChange(config.copy(font = it)) }
        }
        Section("Cor do texto") {
            ColorPicker(config.textColor) { onChange(config.copy(textColor = it)) }
        }

        Button(
            onClick = { onSave(config) },
            enabled = !loadingPhoto && !saving,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text(if (saving) "Salvando…" else "Salvar") }
    }
}

@Composable
private fun Toggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** Prévia com o mesmo desenho do widget (tamanho 4x2). */
@Composable
private fun GospelPreview(config: GospelConfig, gospel: Gospel?) = WithFont(config.font) { GospelPreviewBody(config, gospel) }

@Composable
private fun GospelPreviewBody(config: GospelConfig, gospel: Gospel?) {
    val photo = remember(config.photoPath) { PhotoStorage.load(config.photoPath)?.asImageBitmap() }
    val text = Color(config.textColor)
    val faded = text.copy(alpha = 0.7f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(170.dp)
            .clip(RoundedCornerShape(config.cornerRadius.dp))
            .background(Color(config.backgroundColor)),
    ) {
        if (photo != null) {
            Image(photo, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = config.dim)))
        }
        Row(Modifier.fillMaxSize()) {
            if (config.showLiturgicalColor && gospel != null) {
                Box(Modifier.width(6.dp).fillMaxHeight().background(Color(GospelApi.colorOf(gospel.liturgicalColor))))
            }
            Column(
                Modifier.weight(1f).fillMaxHeight().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                if (gospel == null) {
                    Text("Evangelho do dia", color = text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("Buscando… (precisa de internet)", color = faded, fontSize = 13.sp)
                } else {
                    Text("Evangelho de hoje", color = faded, fontSize = 13.sp)
                    Text(gospel.referenceFull, color = text, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(gospel.dayTitle, color = faded, fontSize = 13.sp, maxLines = 1)
                    if (config.showText) {
                        Text(
                            gospel.firstVerse, color = text, fontSize = 13.sp, maxLines = 3,
                            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
            }
        }
    }
}
