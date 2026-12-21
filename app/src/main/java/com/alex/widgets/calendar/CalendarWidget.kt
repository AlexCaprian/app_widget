package com.alex.widgets.calendar

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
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
import androidx.glance.layout.size
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.alex.widgets.common.PhotoStorage
import com.alex.widgets.event.EventWidget
import com.alex.widgets.common.SystemApps
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class CalendarWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        provideContent {
            val prefs = currentState<Preferences>()
            val config = CalendarConfig.from(prefs)
            CalendarContent(context, appWidgetId, config)
        }
    }

    @Composable
    private fun CalendarContent(context: Context, appWidgetId: Int, config: CalendarConfig) {
        val photo = remember(config.photoPath) { PhotoStorage.load(config.photoPath) }
        val size = LocalSize.current
        val compact = size.height < 150.dp || size.width < 150.dp

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(config.cornerRadius.dp)
                .background(Color(config.backgroundColor))
                .clickable(actionStartActivity(SystemApps.calendar())), // tocar abre a Agenda; segurar abre os ajustes
            contentAlignment = Alignment.Center,
        ) {
            if (photo != null) {
                Image(ImageProvider(photo), null, GlanceModifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Box(GlanceModifier.fillMaxSize().background(Color.Black.copy(alpha = config.dim))) {}
            }
            val today = LocalDate.now()
            if (compact) Compact(today, config) else MonthView(today, config)
        }
    }

    /** Widget pequeno: dia da semana, número grande e mês. */
    @Composable
    private fun Compact(today: LocalDate, config: CalendarConfig) {
        val font = config.font.glance
        val size = LocalSize.current
        val big = minOf(size.height.value * 0.45f, size.width.value * 0.35f).coerceIn(18f, 64f)
        val small = (big * 0.3f).coerceIn(10f, 16f)
        val color = ColorProvider(Color(config.textColor))
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = GlanceModifier.padding(6.dp)) {
            Text(MonthGrid.weekdayName(today), style = TextStyle(fontFamily = font, color = color, fontSize = small.sp), maxLines = 1)
            Text(
                today.dayOfMonth.toString(),
                style = TextStyle(fontFamily = font, color = ColorProvider(Color(config.accentColor)), fontSize = big.sp, fontWeight = FontWeight.Bold),
            )
            Text(MonthGrid.monthName(today), style = TextStyle(fontFamily = font, color = color, fontSize = small.sp), maxLines = 1)
        }
    }

    /** Widget grande: o mês atual inteiro. */
    @Composable
    private fun MonthView(today: LocalDate, config: CalendarConfig) {
        val font = config.font.glance
        val size = LocalSize.current
        val month = YearMonth.from(today)
        val weeks = MonthGrid.weeksUsed(month, config.startsOnMonday)
        val cells = MonthGrid.cells(month, config.startsOnMonday)

        val rowsHeight = size.height.value - 16f
        val unit = minOf(rowsHeight / (weeks + 2.2f), (size.width.value - 16f) / 7f)
        val dayText = (unit * 0.42f).coerceIn(9f, 20f)
        val textColor = Color(config.textColor)
        val color = ColorProvider(textColor)
        val faded = ColorProvider(textColor.copy(alpha = 0.35f))

        Column(GlanceModifier.fillMaxSize().padding(8.dp)) {
            // Cabeçalho: nome do mês
            Text(
                MonthGrid.title(month),
                style = TextStyle(fontFamily = font, color = color, fontSize = (dayText * 1.05f).sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                maxLines = 1,
                modifier = GlanceModifier.fillMaxWidth(),
            )
            // Iniciais dos dias da semana
            Row(GlanceModifier.fillMaxWidth().padding(top = 2.dp)) {
                MonthGrid.weekdayInitials(config.startsOnMonday).forEach { letter ->
                    Text(
                        letter,
                        style = TextStyle(fontFamily = font, color = faded, fontSize = (dayText * 0.8f).sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center),
                        modifier = GlanceModifier.defaultWeight(),
                    )
                }
            }
            // Semanas
            for (w in 0 until weeks) {
                Row(GlanceModifier.fillMaxWidth().defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
                    for (d in 0 until 7) {
                        val date = cells[w * 7 + d]
                        val inMonth = YearMonth.from(date) == month
                        Box(GlanceModifier.defaultWeight().fillMaxHeight(), contentAlignment = Alignment.Center) {
                            when {
                                date == today -> TodayCircle(date.dayOfMonth, (unit * 0.9f).dp, dayText, config)
                                inMonth || config.showOtherMonthDays -> Text(
                                    date.dayOfMonth.toString(),
                                    style = TextStyle(fontFamily = font, color = if (inMonth) color else faded, fontSize = dayText.sp, textAlign = TextAlign.Center),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun TodayCircle(day: Int, diameter: Dp, textSp: Float, config: CalendarConfig) {
        val font = config.font.glance
        Box(
            GlanceModifier.size(diameter).cornerRadius(diameter / 2).background(Color(config.accentColor)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                day.toString(),
                style = TextStyle(fontFamily = font, color = ColorProvider(Color.White), fontSize = textSp.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
            )
        }
    }
}

class CalendarWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CalendarWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        MidnightReceiver.schedule(context)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { PhotoStorage.cleanup(context, photoPrefix(it)) }
    }

    companion object {
        fun photoPrefix(appWidgetId: Int) = "calendar_$appWidgetId"
    }
}

/**
 * Redesenha o calendário e o "Marcar um dia" quando o dia vira (e quando a hora/fuso muda ou o celular reinicia).
 * Usa um alarme RTC sem "wakeup": não acorda o celular; dispara na próxima vez que ele estiver acordado.
 * O alarme se desliga sozinho quando não sobra nenhum desses widgets.
 */
class MidnightReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                CalendarWidget().updateAll(context)
                EventWidget().updateAll(context)
                val manager = GlanceAppWidgetManager(context)
                val anyLeft = manager.getGlanceIds(CalendarWidget::class.java).isNotEmpty() ||
                    manager.getGlanceIds(EventWidget::class.java).isNotEmpty()
                if (anyLeft) schedule(context)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private fun pendingIntent(context: Context) = PendingIntent.getBroadcast(
            context, 0, Intent(context, MidnightReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        fun schedule(context: Context) {
            val nextMidnight = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            context.getSystemService(AlarmManager::class.java)
                .set(AlarmManager.RTC, nextMidnight + 5_000, pendingIntent(context))
        }

        fun cancel(context: Context) {
            context.getSystemService(AlarmManager::class.java).cancel(pendingIntent(context))
        }
    }
}
