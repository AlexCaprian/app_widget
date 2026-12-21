package com.alex.widgets.analog

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.alex.widgets.R
import com.alex.widgets.common.DEFAULT_CORNER_RADIUS

/** Estilos de mostrador. */
enum class DialStyle(val label: String, val drawable: Int) {
    TRACOS("Traços", R.drawable.analog_dial_tracos),
    PONTOS("Pontos", R.drawable.analog_dial_pontos),
    LIMPO("Limpo (4 marcas)", R.drawable.analog_dial_limpo),
    VAZIO("Só ponteiros", R.drawable.analog_dial_vazio),
}

/** Ajustes do relógio analógico. Fica salvo por widget. */
data class AnalogConfig(
    val dial: DialStyle = DialStyle.TRACOS,
    val handColor: Int = 0xFFFFFFFF.toInt(),
    val secondColor: Int = 0xFFFF5252.toInt(),
    val showSeconds: Boolean = false,
    val backgroundColor: Int = 0xFF1E1E2E.toInt(),
    val photoPath: String? = null,
    val dim: Float = 0.3f,
    val cornerRadius: Float = DEFAULT_CORNER_RADIUS,
) {
    fun writeTo(p: MutablePreferences) {
        p[DIAL] = dial.name
        p[HAND_COLOR] = handColor
        p[SECOND_COLOR] = secondColor
        p[SHOW_SECONDS] = showSeconds
        p[BG_COLOR] = backgroundColor
        p[DIM] = dim
        p[CORNER] = cornerRadius
        if (photoPath == null) p.remove(PHOTO) else p[PHOTO] = photoPath
    }

    companion object {
        private val DIAL = stringPreferencesKey("dial")
        private val HAND_COLOR = intPreferencesKey("hand_color")
        private val SECOND_COLOR = intPreferencesKey("second_color")
        private val SHOW_SECONDS = booleanPreferencesKey("show_seconds")
        private val BG_COLOR = intPreferencesKey("bg_color")
        private val PHOTO = stringPreferencesKey("photo_path")
        private val DIM = floatPreferencesKey("dim")
        private val CORNER = floatPreferencesKey("corner_radius")

        fun from(p: Preferences): AnalogConfig {
            val d = AnalogConfig()
            return AnalogConfig(
                dial = p[DIAL]?.let { n -> DialStyle.entries.firstOrNull { it.name == n } } ?: d.dial,
                handColor = p[HAND_COLOR] ?: d.handColor,
                secondColor = p[SECOND_COLOR] ?: d.secondColor,
                showSeconds = p[SHOW_SECONDS] ?: d.showSeconds,
                backgroundColor = p[BG_COLOR] ?: d.backgroundColor,
                photoPath = p[PHOTO],
                dim = p[DIM] ?: d.dim,
                cornerRadius = p[CORNER] ?: d.cornerRadius,
            )
        }
    }
}
