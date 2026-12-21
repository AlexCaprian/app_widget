package com.alex.widgets.gospel

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.alex.widgets.common.PhotoStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

/** Evangelho do dia: referência (ex.: Lucas 1,5-25) e o começo do texto. Tocar abre a liturgia no site. */
class GospelWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            Content(GospelConfig.from(prefs), GospelConfig.readGospel(prefs))
        }
    }

    @Composable
    private fun Content(config: GospelConfig, gospel: Gospel?) {
        val font = config.font.glance
        val photo = remember(config.photoPath) { PhotoStorage.load(config.photoPath) }
        val size = LocalSize.current
        val link = Intent(Intent.ACTION_VIEW, Uri.parse(gospel?.url ?: GospelApi.HOME_URL)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val color = Color(config.textColor)
        val faded = ColorProvider(color.copy(alpha = 0.7f))

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(config.cornerRadius.dp)
                .background(Color(config.backgroundColor))
                .clickable(actionStartActivity(link)), // tocar abre o Evangelho no site; segurar abre os ajustes
        ) {
            if (photo != null) {
                Image(ImageProvider(photo), null, GlanceModifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Box(GlanceModifier.fillMaxSize().background(Color.Black.copy(alpha = config.dim))) {}
            }
            Row(GlanceModifier.fillMaxSize()) {
                if (config.showLiturgicalColor && gospel != null) {
                    Box(GlanceModifier.width(6.dp).fillMaxHeight().background(Color(GospelApi.colorOf(gospel.liturgicalColor)))) {}
                }
                Column(
                    GlanceModifier.defaultWeight().fillMaxHeight().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (gospel == null) {
                        Text("Evangelho do dia", style = TextStyle(fontFamily = font, color = ColorProvider(color), fontSize = 15.sp, fontWeight = FontWeight.Bold))
                        Text("Buscando… (precisa de internet)", style = TextStyle(fontFamily = font, color = faded, fontSize = 12.sp))
                        return@Column
                    }
                    val h = size.height.value
                    val refSize = minOf(h * 0.24f, size.width.value * 0.085f).coerceIn(14f, 26f)
                    val small = (refSize * 0.55f).coerceIn(11f, 14f)
                    Text(
                        "Evangelho · " + label(gospel.date),
                        style = TextStyle(fontFamily = font, color = faded, fontSize = small.sp),
                        maxLines = 1,
                    )
                    Text(
                        gospel.referenceFull,
                        style = TextStyle(fontFamily = font, color = ColorProvider(color), fontSize = refSize.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                    if (h >= 110 && gospel.dayTitle.isNotBlank()) {
                        Text(gospel.dayTitle, style = TextStyle(fontFamily = font, color = faded, fontSize = small.sp), maxLines = 1)
                    }
                    if (config.showText && h >= 150 && gospel.firstVerse.isNotBlank()) {
                        // Quantas linhas cabem no espaço que sobra.
                        val used = small * 1.4f * 2 + refSize * 1.3f + 16f + 6f
                        val lines = ((h - used) / (small * 1.45f)).toInt().coerceIn(1, 12)
                        Text(
                            gospel.firstVerse,
                            style = TextStyle(fontFamily = font, color = ColorProvider(color), fontSize = small.sp),
                            maxLines = lines,
                            modifier = GlanceModifier.fillMaxWidth().padding(top = 6.dp),
                        )
                    }
                }
            }
        }
    }

    /** "2026-12-19" vira "19 dez". */
    private fun label(date: String): String = runCatching {
        LocalDate.parse(date).format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())).removeSuffix(".")
    }.getOrDefault("")
}

class GospelWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = GospelWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        GospelUpdateWorker.schedule(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        GospelUpdateWorker.cancel(context)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { PhotoStorage.cleanup(context, photoPrefix(it)) }
    }

    companion object {
        fun photoPrefix(appWidgetId: Int) = "gospel_$appWidgetId"
    }
}

/**
 * Confere de hora em hora, com internet, se algum widget está com o Evangelho de outro dia.
 * Só baixa a página quando o dia mudou: na prática, 1 download por dia.
 */
class GospelUpdateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val today = LocalDate.now().toString()
        val ids = GlanceAppWidgetManager(applicationContext).getGlanceIds(GospelWidget::class.java)
        val outdated = ids.filter { id ->
            GospelConfig.readGospel(getAppWidgetState(applicationContext, PreferencesGlanceStateDefinition, id))?.date != today
        }
        if (outdated.isEmpty()) return Result.success()
        val gospel = withContext(Dispatchers.IO) { runCatching { GospelApi.fetch() }.getOrNull() }
            ?: return if (runAttemptCount < 3) Result.retry() else Result.success()
        outdated.forEach { id ->
            updateAppWidgetState(applicationContext, id) { GospelConfig.writeGospel(it, gospel) }
            GospelWidget().update(applicationContext, id)
        }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "gospel_update"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<GospelUpdateWorker>(1, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
