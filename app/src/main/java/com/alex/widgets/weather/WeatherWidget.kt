package com.alex.widgets.weather

import android.appwidget.AppWidgetManager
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
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.alex.widgets.common.PhotoStorage
import kotlin.math.roundToInt

class WeatherWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        provideContent {
            val prefs = currentState<Preferences>()
            val config = WeatherConfig.from(prefs)
            WeatherContent(context, appWidgetId, config, WeatherConfig.weatherFrom(prefs))
        }
    }

    @Composable
    private fun WeatherContent(context: Context, appWidgetId: Int, config: WeatherConfig, weather: WeatherNow?) {
        val font = config.font.glance
        val photo = remember(config.photoPath) { PhotoStorage.load(config.photoPath) }
        val openSettings = Intent(context, WeatherConfigActivity::class.java)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            .setData(Uri.parse("meuswidgets://weather/$appWidgetId"))

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(config.cornerRadius.dp)
                .background(Color(config.backgroundColor))
                .clickable(actionStartActivity(openSettings)),
            contentAlignment = Alignment.Center,
        ) {
            if (photo != null) {
                Image(ImageProvider(photo), null, GlanceModifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Box(GlanceModifier.fillMaxSize().background(Color.Black.copy(alpha = config.dim))) {}
            }
            val color = ColorProvider(Color(config.textColor))
            when {
                config.city == null -> Text(
                    "Toque para escolher a cidade",
                    style = TextStyle(fontFamily = font, color = color, fontSize = 14.sp),
                    modifier = GlanceModifier.padding(8.dp),
                )
                weather == null -> Text(
                    "${config.city.name}\nCarregando…",
                    style = TextStyle(fontFamily = font, color = color, fontSize = 14.sp),
                    modifier = GlanceModifier.padding(8.dp),
                )
                else -> WeatherInfo(config.city, weather, color, font)
            }
        }
    }

    /** O que aparece depende do tamanho: pequeno mostra só o essencial, grande mostra tudo. */
    @Composable
    private fun WeatherInfo(city: City, weather: WeatherNow, color: ColorProvider, font: androidx.glance.text.FontFamily) {
        val size = LocalSize.current
        val roomy = size.height >= 100.dp
        val (description, emoji) = WeatherApi.describe(weather.code, weather.isDay)
        val tempSize = minOf(size.height.value * (if (roomy) 0.32f else 0.42f), size.width.value * 0.22f).coerceIn(16f, 64f)
        val smallSize = (tempSize * 0.3f).coerceIn(11f, 16f)

        Column(
            modifier = GlanceModifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(city.name, style = TextStyle(fontFamily = font, color = color, fontSize = smallSize.sp, fontWeight = FontWeight.Medium), maxLines = 1)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(emoji, style = TextStyle(fontFamily = font, fontSize = (tempSize * 0.75f).sp))
                Spacer(GlanceModifier.width(6.dp))
                Text(
                    "${weather.temperature.roundToInt()}°",
                    style = TextStyle(fontFamily = font, color = color, fontSize = tempSize.sp, fontWeight = FontWeight.Bold),
                )
            }
            if (roomy) {
                Text(description, style = TextStyle(fontFamily = font, color = color, fontSize = smallSize.sp), maxLines = 1)
                Text(
                    "Máx ${weather.max.roundToInt()}°  ·  Mín ${weather.min.roundToInt()}°",
                    style = TextStyle(fontFamily = font, color = color, fontSize = smallSize.sp),
                    maxLines = 1,
                )
            }
        }
    }
}

class WeatherWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WeatherWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WeatherUpdateWorker.schedule(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        WeatherUpdateWorker.cancel(context)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { PhotoStorage.cleanup(context, photoPrefix(it)) }
    }

    companion object {
        fun photoPrefix(appWidgetId: Int) = "weather_$appWidgetId"
    }
}
