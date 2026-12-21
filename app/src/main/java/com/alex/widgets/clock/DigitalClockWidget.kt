package com.alex.widgets.clock

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.alex.widgets.R
import com.alex.widgets.common.PhotoStorage
import com.alex.widgets.common.SystemApps

class DigitalClockWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        provideContent {
            val config = ClockConfig.from(currentState<Preferences>())
            ClockContent(context, appWidgetId, config)
        }
    }

    @Composable
    private fun ClockContent(context: Context, appWidgetId: Int, config: ClockConfig) {
        val photo = remember(config.photoPath) { PhotoStorage.load(config.photoPath) }

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(config.cornerRadius.dp)
                .background(Color(config.backgroundColor))
                .clickable(actionStartActivity(SystemApps.clock(context))), // tocar abre o Relógio; segurar abre os ajustes
            contentAlignment = Alignment.Center,
        ) {
            if (photo != null) {
                Image(
                    provider = ImageProvider(photo),
                    contentDescription = null,
                    modifier = GlanceModifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
                Box(GlanceModifier.fillMaxSize().background(Color.Black.copy(alpha = config.dim))) {}
            }
            // TextClock se atualiza sozinho a cada minuto, sem gastar bateria com atualizações do widget.
            val size = LocalSize.current
            // Widget estreito e alto (ex.: 1x2): horas em cima, minutos embaixo.
            val stacked = size.height.value > size.width.value * 1.3f
            AndroidRemoteViews(remoteViews = clockViews(context, config, fittingTextSize(config, stacked), stacked))
        }
    }

    /**
     * O tamanho escolhido nos ajustes é o máximo: se o widget estiver pequeno,
     * o texto encolhe para caber na largura e na altura.
     */
    @Composable
    private fun fittingTextSize(config: ClockConfig, stacked: Boolean): Float {
        val size = LocalSize.current
        // Altura de hora + data, em múltiplos do tamanho da hora (empilhado = 2 linhas de hora).
        val linesHeight = when {
            stacked && config.showDate -> 2.8f
            stacked -> 2.3f
            config.showDate -> 1.6f
            else -> 1.2f
        }
        val byHeight = (size.height.value - 8f) / linesHeight
        // "12:34" ocupa cerca de 3 vezes o tamanho da fonte; "12" empilhado, cerca de 1,3.
        val byWidth = (size.width.value - 12f) / (if (stacked) 1.3f else 3.1f)
        return minOf(config.textSizeSp, byHeight, byWidth).coerceAtLeast(12f)
    }

    private fun clockViews(context: Context, config: ClockConfig, timeSize: Float, stacked: Boolean): RemoteViews =
        RemoteViews(context.packageName, config.font.layoutRes).apply {
            if (stacked) {
                setCharSequence(R.id.clock_time, "setFormat24Hour", "HH\nmm")
                setCharSequence(R.id.clock_time, "setFormat12Hour", "HH\nmm")
                setCharSequence(R.id.clock_date, "setFormat24Hour", "EEE\nd MMM")
                setCharSequence(R.id.clock_date, "setFormat12Hour", "EEE\nd MMM")
            }
            // Em dp (não sp) para o texto não estourar o widget quando a fonte do sistema está grande.
            setTextColor(R.id.clock_time, config.textColor)
            setTextViewTextSize(R.id.clock_time, TypedValue.COMPLEX_UNIT_DIP, timeSize)
            setTextColor(R.id.clock_date, config.textColor)
            setTextViewTextSize(R.id.clock_date, TypedValue.COMPLEX_UNIT_DIP, (timeSize * 0.28f).coerceAtLeast(10f))
            setViewVisibility(R.id.clock_date, if (config.showDate) View.VISIBLE else View.GONE)
        }
}

class DigitalClockWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DigitalClockWidget()

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { PhotoStorage.cleanup(context, photoPrefix(it)) }
    }

    companion object {
        fun photoPrefix(appWidgetId: Int) = "clock_$appWidgetId"
    }
}
