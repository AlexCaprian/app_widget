package com.alex.widgets.event

import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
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
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.alex.widgets.calendar.MidnightReceiver
import com.alex.widgets.common.PhotoStorage

/** "Marcar um dia": quantos dias faltam para uma data; no dia, "É hoje!" (e o horário, se tiver). */
class EventWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { Content(EventConfig.from(currentState<Preferences>())) }
    }

    @Composable
    private fun Content(config: EventConfig) {
        val font = config.font.glance
        val photo = remember(config.photoPath) { PhotoStorage.load(config.photoPath) }
        val size = LocalSize.current
        val h = size.height.value
        val w = size.width.value
        val texts = EventFormat.texts(config)
        val color = Color(config.textColor)
        val faded = ColorProvider(color.copy(alpha = 0.75f))
        // Tocar abre a Agenda no dia marcado; segurar abre os ajustes.
        val agenda = Intent(
            Intent.ACTION_VIEW,
            CalendarContract.CONTENT_URI.buildUpon().appendPath("time").appendPath(config.epochMillis().toString()).build(),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        val showTitle = config.title.isNotBlank() && h >= 70
        val showFooter = h >= 90
        val small = (minOf(h, w) * 0.1f).coerceIn(11f, 16f)
        // Palavras ("É hoje!") são mais largas que números.
        val big = if (texts.isWord) minOf(h * 0.3f, w * 0.17f).coerceIn(16f, 48f)
        else minOf(h * 0.42f, w * 0.3f).coerceIn(18f, 80f)

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(config.cornerRadius.dp)
                .background(Color(config.backgroundColor))
                .clickable(actionStartActivity(agenda)),
            contentAlignment = Alignment.Center,
        ) {
            if (photo != null) {
                Image(ImageProvider(photo), null, GlanceModifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Box(GlanceModifier.fillMaxSize().background(Color.Black.copy(alpha = config.dim))) {}
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = GlanceModifier.padding(8.dp)) {
                if (showTitle) {
                    Text(
                        config.title,
                        style = TextStyle(fontFamily = font, color = ColorProvider(color), fontSize = (small * 1.1f).sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center),
                        maxLines = 1,
                    )
                }
                if (!texts.isWord && h >= 110) {
                    Text("faltam", style = TextStyle(fontFamily = font, color = faded, fontSize = small.sp), maxLines = 1)
                }
                Text(
                    texts.big,
                    style = TextStyle(fontFamily = font, color = ColorProvider(Color(config.accentColor)), fontSize = big.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                    maxLines = 1,
                )
                if (texts.unit != null) {
                    Text(texts.unit, style = TextStyle(fontFamily = font, color = ColorProvider(color), fontSize = (small * 1.1f).sp), maxLines = 1)
                }
                if (showFooter) {
                    Text(
                        texts.footer,
                        style = TextStyle(fontFamily = font, color = faded, fontSize = small.sp, textAlign = TextAlign.Center),
                        maxLines = 1,
                        modifier = GlanceModifier.padding(top = 2.dp),
                    )
                }
            }
        }
    }
}

class EventWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = EventWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        // O mesmo alarme da meia-noite do calendário: troca "faltam 2" por "Amanhã", "É hoje!"…
        MidnightReceiver.schedule(context)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { PhotoStorage.cleanup(context, photoPrefix(it)) }
    }

    companion object {
        fun photoPrefix(appWidgetId: Int) = "event_$appWidgetId"
    }
}
