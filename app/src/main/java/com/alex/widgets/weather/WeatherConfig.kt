package com.alex.widgets.weather

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.alex.widgets.common.DEFAULT_CORNER_RADIUS
import com.alex.widgets.common.WidgetFont

/** Ajustes do widget de clima. Fica salvo por widget. */
data class WeatherConfig(
    val city: City? = null,
    val textColor: Int = 0xFFFFFFFF.toInt(),
    val font: WidgetFont = WidgetFont.PADRAO,
    val backgroundColor: Int = 0xFF1565C0.toInt(),
    val photoPath: String? = null,
    val dim: Float = 0.3f,
    val cornerRadius: Float = DEFAULT_CORNER_RADIUS,
) {
    fun writeTo(p: MutablePreferences) {
        if (city == null) {
            listOf(CITY_NAME, CITY_DETAIL).forEach { p.remove(it) }
            listOf(LAT, LON).forEach { p.remove(it) }
        } else {
            p[CITY_NAME] = city.name
            p[CITY_DETAIL] = city.detail
            p[LAT] = city.latitude
            p[LON] = city.longitude
        }
        p[TEXT_COLOR] = textColor
        p[FONT] = font.name
        p[BG_COLOR] = backgroundColor
        p[DIM] = dim
        p[CORNER] = cornerRadius
        if (photoPath == null) p.remove(PHOTO) else p[PHOTO] = photoPath
    }

    companion object {
        private val CITY_NAME = stringPreferencesKey("city_name")
        private val CITY_DETAIL = stringPreferencesKey("city_detail")
        private val LAT = doublePreferencesKey("lat")
        private val LON = doublePreferencesKey("lon")
        private val TEXT_COLOR = intPreferencesKey("text_color")
        private val FONT = stringPreferencesKey("font")
        private val BG_COLOR = intPreferencesKey("bg_color")
        private val PHOTO = stringPreferencesKey("photo_path")
        private val DIM = floatPreferencesKey("dim")
        private val CORNER = floatPreferencesKey("corner_radius")

        private val TEMP = doublePreferencesKey("w_temp")
        private val CODE = intPreferencesKey("w_code")
        private val IS_DAY = booleanPreferencesKey("w_is_day")
        private val MAX = doublePreferencesKey("w_max")
        private val MIN = doublePreferencesKey("w_min")
        private val UPDATED = longPreferencesKey("w_updated")

        fun from(p: Preferences): WeatherConfig {
            val d = WeatherConfig()
            val name = p[CITY_NAME]
            val lat = p[LAT]
            val lon = p[LON]
            return WeatherConfig(
                city = if (name != null && lat != null && lon != null) City(name, p[CITY_DETAIL].orEmpty(), lat, lon) else null,
                textColor = p[TEXT_COLOR] ?: d.textColor,
                font = WidgetFont.from(p[FONT]),
                backgroundColor = p[BG_COLOR] ?: d.backgroundColor,
                photoPath = p[PHOTO],
                dim = p[DIM] ?: d.dim,
                cornerRadius = p[CORNER] ?: d.cornerRadius,
            )
        }

        fun weatherFrom(p: Preferences): WeatherNow? {
            val temp = p[TEMP] ?: return null
            return WeatherNow(
                temperature = temp,
                code = p[CODE] ?: 0,
                isDay = p[IS_DAY] ?: true,
                max = p[MAX] ?: temp,
                min = p[MIN] ?: temp,
                updatedAt = p[UPDATED] ?: 0L,
            )
        }

        fun writeWeather(p: MutablePreferences, w: WeatherNow?) {
            if (w == null) {
                listOf(TEMP, MAX, MIN).forEach { p.remove(it) }
                p.remove(CODE); p.remove(IS_DAY); p.remove(UPDATED)
                return
            }
            p[TEMP] = w.temperature
            p[CODE] = w.code
            p[IS_DAY] = w.isDay
            p[MAX] = w.max
            p[MIN] = w.min
            p[UPDATED] = w.updatedAt
        }
    }
}
