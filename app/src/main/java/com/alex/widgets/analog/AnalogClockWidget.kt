package com.alex.widgets.analog

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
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
import androidx.glance.layout.padding
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.alex.widgets.R
import com.alex.widgets.common.PhotoStorage
import com.alex.widgets.common.SystemApps

class AnalogClockWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        provideContent {
            val config = AnalogConfig.from(currentState<Preferences>())
            AnalogContent(context, appWidgetId, config)
        }
    }

    @Composable
    private fun AnalogContent(context: Context, appWidgetId: Int, config: AnalogConfig) {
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
                Image(ImageProvider(photo), null, GlanceModifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Box(GlanceModifier.fillMaxSize().background(Color.Black.copy(alpha = config.dim))) {}
            }
            // O AnalogClock do Android gira os ponteiros sozinho: o app não acorda para atualizar.
            AndroidRemoteViews(
                remoteViews = clockViews(context, config),
                modifier = GlanceModifier.fillMaxSize().padding(8.dp),
            )
        }
    }

    private fun clockViews(context: Context, config: AnalogConfig): RemoteViews {
        val layout = if (config.showSeconds) R.layout.analog_clock_seconds else R.layout.analog_clock_plain
        return RemoteViews(context.packageName, layout).apply {
            // Trocar mostrador e cores só é possível a partir do Android 12.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val id = R.id.analog_clock
                setIcon(id, "setDial", Icon.createWithResource(context, config.dial.drawable))
                val hands = ColorStateList.valueOf(config.handColor)
                setColorStateList(id, "setDialTintList", hands)
                setColorStateList(id, "setHourHandTintList", hands)
                setColorStateList(id, "setMinuteHandTintList", hands)
                if (config.showSeconds) setColorStateList(id, "setSecondHandTintList", ColorStateList.valueOf(config.secondColor))
            }
        }
    }
}

class AnalogClockWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AnalogClockWidget()

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { PhotoStorage.cleanup(context, photoPrefix(it)) }
    }

    companion object {
        fun photoPrefix(appWidgetId: Int) = "analog_$appWidgetId"
    }
}
