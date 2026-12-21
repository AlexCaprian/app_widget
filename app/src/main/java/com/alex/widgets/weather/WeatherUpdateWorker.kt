package com.alex.widgets.weather

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/** Busca o clima de todos os widgets de clima a cada 30 minutos, quando há internet. */
class WeatherUpdateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val ids = GlanceAppWidgetManager(applicationContext).getGlanceIds(WeatherWidget::class.java)
        var failed = false
        ids.forEach { id -> if (!refresh(applicationContext, id)) failed = true }
        return if (failed && runAttemptCount < 3) Result.retry() else Result.success()
    }

    companion object {
        private const val WORK_NAME = "weather_update"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<WeatherUpdateWorker>(30, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }

        /** Busca o clima de um widget e redesenha. Devolve false se não conseguiu buscar. */
        suspend fun refresh(context: Context, id: GlanceId): Boolean {
            val prefs = getAppWidgetState(context, PreferencesGlanceStateDefinition, id)
            val city = WeatherConfig.from(prefs).city ?: return true
            val weather = runCatching { WeatherApi.fetch(city.latitude, city.longitude) }.getOrNull() ?: return false
            updateAppWidgetState(context, id) { WeatherConfig.writeWeather(it, weather) }
            WeatherWidget().update(context, id)
            return true
        }
    }
}
