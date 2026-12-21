package com.alex.widgets.clock

import android.graphics.Typeface
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.alex.widgets.R
import com.alex.widgets.common.DEFAULT_CORNER_RADIUS

/** Fontes disponíveis. Cada uma tem um layout próprio, porque o widget não troca a fonte em tempo real. */
enum class ClockFont(
    val label: String,
    val layoutRes: Int,
    val family: FontFamily,
    val weight: FontWeight,
) {
    PADRAO("Roboto", R.layout.clock_text_padrao, FontFamily.SansSerif, FontWeight.Normal),
    FINA("Roboto Light", R.layout.clock_text_fina, FontFamily.SansSerif, FontWeight.Light),
    CONDENSADA("Roboto Condensed", R.layout.clock_text_condensada, FontFamily.SansSerif, FontWeight.Medium),
    SERIFADA("Noto Serif", R.layout.clock_text_serifada, FontFamily.Serif, FontWeight.Normal),
    MONO("Droid Sans Mono", R.layout.clock_text_mono, FontFamily.Monospace, FontWeight.Normal),
    CURSIVA("Dancing Script", R.layout.clock_text_cursiva, FontFamily.Cursive, FontWeight.Normal),
    MAQUINA(
        "Cutive Mono",
        R.layout.clock_text_maquina,
        // Fonte do próprio Android (Cutive Mono), com cara de máquina de escrever.
        FontFamily(Typeface.create("serif-monospace", Typeface.NORMAL)),
        FontWeight.Normal,
    ),
}

/** Tudo o que a pessoa pode ajustar no relógio digital. Fica salvo por widget. */
data class ClockConfig(
    val textColor: Int = 0xFFFFFFFF.toInt(),
    val textSizeSp: Float = 56f,
    val font: ClockFont = ClockFont.PADRAO,
    val showDate: Boolean = true,
    val backgroundColor: Int = 0xFF1E1E2E.toInt(),
    val photoPath: String? = null,
    /** Quanto escurecer a foto (0 = nada, 0.7 = bem escuro), para o texto ficar legível. */
    val dim: Float = 0.3f,
    val cornerRadius: Float = DEFAULT_CORNER_RADIUS,
) {
    fun writeTo(p: MutablePreferences) {
        p[TEXT_COLOR] = textColor
        p[TEXT_SIZE] = textSizeSp
        p[FONT] = font.name
        p[SHOW_DATE] = showDate
        p[BG_COLOR] = backgroundColor
        p[DIM] = dim
        p[CORNER] = cornerRadius
        if (photoPath == null) p.remove(PHOTO) else p[PHOTO] = photoPath
    }

    companion object {
        private val TEXT_COLOR = intPreferencesKey("text_color")
        private val TEXT_SIZE = floatPreferencesKey("text_size")
        private val FONT = stringPreferencesKey("font")
        private val SHOW_DATE = booleanPreferencesKey("show_date")
        private val BG_COLOR = intPreferencesKey("bg_color")
        private val PHOTO = stringPreferencesKey("photo_path")
        private val DIM = floatPreferencesKey("dim")
        private val CORNER = floatPreferencesKey("corner_radius")

        fun from(p: Preferences): ClockConfig {
            val d = ClockConfig()
            return ClockConfig(
                textColor = p[TEXT_COLOR] ?: d.textColor,
                textSizeSp = p[TEXT_SIZE] ?: d.textSizeSp,
                font = p[FONT]?.let { n -> ClockFont.entries.firstOrNull { it.name == n } } ?: d.font,
                showDate = p[SHOW_DATE] ?: d.showDate,
                backgroundColor = p[BG_COLOR] ?: d.backgroundColor,
                photoPath = p[PHOTO],
                dim = p[DIM] ?: d.dim,
                cornerRadius = p[CORNER] ?: d.cornerRadius,
            )
        }

    }
}
