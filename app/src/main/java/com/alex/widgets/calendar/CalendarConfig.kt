package com.alex.widgets.calendar

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.alex.widgets.common.DEFAULT_CORNER_RADIUS
import com.alex.widgets.common.WidgetFont
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** Ajustes do calendário. Fica salvo por widget. */
data class CalendarConfig(
    val textColor: Int = 0xFFFFFFFF.toInt(),
    val font: WidgetFont = WidgetFont.PADRAO,
    /** Cor do círculo de "hoje". */
    val accentColor: Int = 0xFFFF7043.toInt(),
    val backgroundColor: Int = 0xFF1E1E2E.toInt(),
    val photoPath: String? = null,
    val dim: Float = 0.3f,
    val cornerRadius: Float = DEFAULT_CORNER_RADIUS,
    val startsOnMonday: Boolean = false,
    val showOtherMonthDays: Boolean = true,
) {
    fun writeTo(p: MutablePreferences) {
        p[TEXT_COLOR] = textColor
        p[FONT] = font.name
        p[ACCENT] = accentColor
        p[BG_COLOR] = backgroundColor
        p[DIM] = dim
        p[CORNER] = cornerRadius
        p[MONDAY] = startsOnMonday
        p[OTHER_DAYS] = showOtherMonthDays
        if (photoPath == null) p.remove(PHOTO) else p[PHOTO] = photoPath
    }

    companion object {
        private val TEXT_COLOR = intPreferencesKey("text_color")
        private val FONT = stringPreferencesKey("font")
        private val ACCENT = intPreferencesKey("accent_color")
        private val BG_COLOR = intPreferencesKey("bg_color")
        private val PHOTO = stringPreferencesKey("photo_path")
        private val DIM = floatPreferencesKey("dim")
        private val CORNER = floatPreferencesKey("corner_radius")
        private val MONDAY = booleanPreferencesKey("starts_monday")
        private val OTHER_DAYS = booleanPreferencesKey("other_month_days")

        fun from(p: Preferences): CalendarConfig {
            val d = CalendarConfig()
            return CalendarConfig(
                textColor = p[TEXT_COLOR] ?: d.textColor,
                font = WidgetFont.from(p[FONT]),
                accentColor = p[ACCENT] ?: d.accentColor,
                backgroundColor = p[BG_COLOR] ?: d.backgroundColor,
                photoPath = p[PHOTO],
                dim = p[DIM] ?: d.dim,
                cornerRadius = p[CORNER] ?: d.cornerRadius,
                startsOnMonday = p[MONDAY] ?: d.startsOnMonday,
                showOtherMonthDays = p[OTHER_DAYS] ?: d.showOtherMonthDays,
            )
        }
    }
}

/** Contas de calendário usadas pelo widget e pela prévia. */
object MonthGrid {
    private val locale get() = Locale.getDefault()

    fun firstDay(startsOnMonday: Boolean) = if (startsOnMonday) DayOfWeek.MONDAY else DayOfWeek.SUNDAY

    /** As 7 iniciais dos dias da semana, na ordem certa (ex.: D S T Q Q S S). */
    fun weekdayInitials(startsOnMonday: Boolean): List<String> {
        val first = firstDay(startsOnMonday)
        return (0L until 7L).map { first.plus(it).getDisplayName(TextStyle.NARROW, locale).uppercase(locale) }
    }

    /** 6 semanas x 7 dias, começando no domingo (ou segunda) antes do dia 1. */
    fun cells(month: YearMonth, startsOnMonday: Boolean): List<LocalDate> {
        val first = month.atDay(1)
        val shift = (first.dayOfWeek.value - firstDay(startsOnMonday).value + 7) % 7
        val start = first.minusDays(shift.toLong())
        return (0L until 42L).map { start.plusDays(it) }
    }

    /** Quantas semanas o mês realmente ocupa (4 a 6), para não sobrar linha vazia. */
    fun weeksUsed(month: YearMonth, startsOnMonday: Boolean): Int {
        val cells = cells(month, startsOnMonday)
        return (0 until 6).count { w -> cells.subList(w * 7, w * 7 + 7).any { YearMonth.from(it) == month } }
    }

    fun title(month: YearMonth): String =
        month.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale)).replaceFirstChar { it.titlecase(locale) }

    fun weekdayName(date: LocalDate): String =
        date.dayOfWeek.getDisplayName(TextStyle.FULL, locale).replaceFirstChar { it.titlecase(locale) }

    fun monthName(date: LocalDate): String =
        date.month.getDisplayName(TextStyle.FULL, locale).replaceFirstChar { it.titlecase(locale) }
}
