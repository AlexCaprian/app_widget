package com.alex.widgets.gospel

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.alex.widgets.common.DEFAULT_CORNER_RADIUS
import com.alex.widgets.common.WidgetFont

/** Ajustes do Evangelho do dia. Fica salvo por widget. */
data class GospelConfig(
    val textColor: Int = 0xFFFFFFFF.toInt(),
    val font: WidgetFont = WidgetFont.PADRAO,
    val backgroundColor: Int = 0xFF1E1E2E.toInt(),
    val photoPath: String? = null,
    val dim: Float = 0.4f,
    val cornerRadius: Float = DEFAULT_CORNER_RADIUS,
    /** Mostrar o começo do texto, quando o widget tem espaço. */
    val showText: Boolean = true,
    /** Faixa lateral com a cor litúrgica do dia (roxo, verde…). */
    val showLiturgicalColor: Boolean = true,
) {
    fun writeTo(p: MutablePreferences) {
        p[TEXT_COLOR] = textColor
        p[FONT] = font.name
        p[BG_COLOR] = backgroundColor
        p[DIM] = dim
        p[CORNER] = cornerRadius
        p[SHOW_TEXT] = showText
        p[SHOW_COLOR] = showLiturgicalColor
        if (photoPath == null) p.remove(PHOTO) else p[PHOTO] = photoPath
    }

    companion object {
        private val TEXT_COLOR = intPreferencesKey("text_color")
        private val FONT = stringPreferencesKey("font")
        private val BG_COLOR = intPreferencesKey("bg_color")
        private val PHOTO = stringPreferencesKey("photo_path")
        private val DIM = floatPreferencesKey("dim")
        private val CORNER = floatPreferencesKey("corner_radius")
        private val SHOW_TEXT = booleanPreferencesKey("show_text")
        private val SHOW_COLOR = booleanPreferencesKey("show_liturgical_color")

        // Último Evangelho buscado (g_ = dados, não ajustes).
        private val G_DATE = stringPreferencesKey("g_date")
        private val G_TITLE = stringPreferencesKey("g_title")
        private val G_COLOR = stringPreferencesKey("g_color")
        private val G_REF = stringPreferencesKey("g_ref")
        private val G_VERSE = stringPreferencesKey("g_verse")
        private val G_URL = stringPreferencesKey("g_url")

        fun from(p: Preferences): GospelConfig {
            val d = GospelConfig()
            return GospelConfig(
                textColor = p[TEXT_COLOR] ?: d.textColor,
                font = WidgetFont.from(p[FONT]),
                backgroundColor = p[BG_COLOR] ?: d.backgroundColor,
                photoPath = p[PHOTO],
                dim = p[DIM] ?: d.dim,
                cornerRadius = p[CORNER] ?: d.cornerRadius,
                showText = p[SHOW_TEXT] ?: d.showText,
                showLiturgicalColor = p[SHOW_COLOR] ?: d.showLiturgicalColor,
            )
        }

        fun readGospel(p: Preferences): Gospel? {
            val ref = p[G_REF] ?: return null
            return Gospel(
                date = p[G_DATE].orEmpty(),
                dayTitle = p[G_TITLE].orEmpty(),
                liturgicalColor = p[G_COLOR].orEmpty(),
                reference = ref,
                firstVerse = p[G_VERSE].orEmpty(),
                url = p[G_URL] ?: GospelApi.HOME_URL,
            )
        }

        fun writeGospel(p: MutablePreferences, g: Gospel?) {
            if (g == null) return
            p[G_DATE] = g.date
            p[G_TITLE] = g.dayTitle
            p[G_COLOR] = g.liturgicalColor
            p[G_REF] = g.reference
            p[G_VERSE] = g.firstVerse.take(600)
            p[G_URL] = g.url
        }
    }
}
