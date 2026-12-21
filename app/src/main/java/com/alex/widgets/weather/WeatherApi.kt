package com.alex.widgets.weather

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

data class City(
    val name: String,
    /** Estado e país, ex.: "Piauí, Brasil". */
    val detail: String,
    val latitude: Double,
    val longitude: Double,
)

data class WeatherNow(
    val temperature: Double,
    val code: Int,
    val isDay: Boolean,
    val max: Double,
    val min: Double,
    val updatedAt: Long,
)

/** Open-Meteo: grátis, sem cadastro e sem chave. */
object WeatherApi {

    suspend fun searchCities(query: String): List<City> = withContext(Dispatchers.IO) {
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        val json = JSONObject(get("https://geocoding-api.open-meteo.com/v1/search?name=$q&count=10&language=pt&format=json"))
        val results = json.optJSONArray("results") ?: return@withContext emptyList()
        (0 until results.length()).map { i ->
            val r = results.getJSONObject(i)
            City(
                name = r.getString("name"),
                detail = listOfNotNull(r.optString("admin1").ifBlank { null }, r.optString("country").ifBlank { null })
                    .joinToString(", "),
                latitude = r.getDouble("latitude"),
                longitude = r.getDouble("longitude"),
            )
        }
    }

    suspend fun fetch(latitude: Double, longitude: Double): WeatherNow = withContext(Dispatchers.IO) {
        val url = String.format(
            Locale.US,
            "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f" +
                "&current=temperature_2m,weather_code,is_day" +
                "&daily=temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=1",
            latitude, longitude,
        )
        val json = JSONObject(get(url))
        val current = json.getJSONObject("current")
        val daily = json.getJSONObject("daily")
        WeatherNow(
            temperature = current.getDouble("temperature_2m"),
            code = current.getInt("weather_code"),
            isDay = current.optInt("is_day", 1) == 1,
            max = daily.getJSONArray("temperature_2m_max").getDouble(0),
            min = daily.getJSONArray("temperature_2m_min").getDouble(0),
            updatedAt = System.currentTimeMillis(),
        )
    }

    private fun get(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 10_000
        conn.readTimeout = 10_000
        try {
            if (conn.responseCode !in 200..299) throw IOException("HTTP ${conn.responseCode}")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    /** Descrição e emoji para os códigos de tempo da OMM que o Open-Meteo usa. */
    fun describe(code: Int, isDay: Boolean): Pair<String, String> = when (code) {
        0 -> "Céu limpo" to if (isDay) "☀️" else "🌙"
        1 -> "Poucas nuvens" to if (isDay) "🌤️" else "🌙"
        2 -> "Parcialmente nublado" to "⛅"
        3 -> "Nublado" to "☁️"
        45, 48 -> "Neblina" to "🌫️"
        51, 53, 55, 56, 57 -> "Garoa" to "🌦️"
        61, 63, 66 -> "Chuva" to "🌧️"
        65, 67 -> "Chuva forte" to "🌧️"
        71, 73, 75, 77, 85, 86 -> "Neve" to "❄️"
        80, 81 -> "Pancadas de chuva" to "🌦️"
        82 -> "Pancadas fortes" to "⛈️"
        95, 96, 99 -> "Trovoada" to "⛈️"
        else -> "—" to "🌡️"
    }
}
