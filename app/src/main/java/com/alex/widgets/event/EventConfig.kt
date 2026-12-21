package com.alex.widgets.event

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.alex.widgets.common.DEFAULT_CORNER_RADIUS
import com.alex.widgets.common.WidgetFont
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Ajustes do "Marcar um dia". Fica salvo por widget. */
data class EventConfig(
    /** O que vai acontecer (ex.: "Viagem"). Pode ficar vazio. */
    val title: String = "",
    val date: LocalDate = LocalDate.now().plusDays(7),
    /** Horário opcional. */
    val time: LocalTime? = null,
    val textColor: Int = 0xFFFFFFFF.toInt(),
    val font: WidgetFont = WidgetFont.PADRAO,
    /** Cor do número / do "É hoje!". */
    val accentColor: Int = 0xFFFFC107.toInt(),
    val backgroundColor: Int = 0xFF1E1E2E.toInt(),
    val photoPath: String? = null,
    val dim: Float = 0.35f,
    val cornerRadius: Float = DEFAULT_CORNER_RADIUS,
) {
    /** Dias que faltam (0 = hoje, negativo = já passou). */
    fun daysLeft(today: LocalDate = LocalDate.now()): Long = ChronoUnit.DAYS.between(today, date)

    /** Momento do evento, para abrir a Agenda nesse dia. */
    fun epochMillis(): Long =
        date.atTime(time ?: LocalTime.NOON).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    fun writeTo(p: MutablePreferences) {
        p[TITLE] = title
        p[DATE] = date.toEpochDay()
        if (time == null) p.remove(TIME) else p[TIME] = time.toSecondOfDay() / 60
        p[TEXT_COLOR] = textColor
        p[FONT] = font.name
        p[ACCENT] = accentColor
        p[BG_COLOR] = backgroundColor
        p[DIM] = dim
        p[CORNER] = cornerRadius
        if (photoPath == null) p.remove(PHOTO) else p[PHOTO] = photoPath
    }

    companion object {
        private val TITLE = stringPreferencesKey("title")
        private val DATE = longPreferencesKey("date_epoch_day")
        private val TIME = intPreferencesKey("time_minutes")
        private val TEXT_COLOR = intPreferencesKey("text_color")
        private val FONT = stringPreferencesKey("font")
        private val ACCENT = intPreferencesKey("accent_color")
        private val BG_COLOR = intPreferencesKey("bg_color")
        private val PHOTO = stringPreferencesKey("photo_path")
        private val DIM = floatPreferencesKey("dim")
        private val CORNER = floatPreferencesKey("corner_radius")

        fun from(p: Preferences): EventConfig {
            val d = EventConfig()
            return EventConfig(
                title = p[TITLE] ?: d.title,
                date = p[DATE]?.let(LocalDate::ofEpochDay) ?: d.date,
                time = p[TIME]?.let { LocalTime.of(it / 60, it % 60) },
                textColor = p[TEXT_COLOR] ?: d.textColor,
                font = WidgetFont.from(p[FONT]),
                accentColor = p[ACCENT] ?: d.accentColor,
                backgroundColor = p[BG_COLOR] ?: d.backgroundColor,
                photoPath = p[PHOTO],
                dim = p[DIM] ?: d.dim,
                cornerRadius = p[CORNER] ?: d.cornerRadius,
            )
        }
    }
}

/** Os textos que o widget e a prévia mostram. */
data class EventTexts(val big: String, val unit: String?, val footer: String, val isWord: Boolean)

object EventFormat {
    private val locale get() = Locale.getDefault()

    fun time(t: LocalTime): String = t.format(DateTimeFormatter.ofPattern("HH:mm"))

    /** Ex.: "sáb, 25 de dez · 15:00". */
    fun dateLine(config: EventConfig): String {
        val d = config.date.format(DateTimeFormatter.ofPattern("EEE, d 'de' MMM", locale)).replace(".", "")
        return config.time?.let { "$d · ${time(it)}" } ?: d
    }

    fun texts(config: EventConfig, today: LocalDate = LocalDate.now()): EventTexts {
        val days = config.daysLeft(today)
        val at = config.time?.let { "às ${time(it)}" }
        return when {
            days == 0L -> EventTexts("É hoje!", null, at ?: dateLine(config), isWord = true)
            days == 1L -> EventTexts("Amanhã", null, at ?: dateLine(config), isWord = true)
            days > 1L -> EventTexts(days.toString(), "dias", dateLine(config), isWord = false)
            days == -1L -> EventTexts("Já foi", null, "foi ontem", isWord = true)
            else -> EventTexts("Já foi", null, "há ${-days} dias", isWord = true)
        }
    }
}
