package com.alex.widgets.common

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.provider.CalendarContract

/** Apps do próprio celular que os widgets abrem ao toque. */
object SystemApps {
    /**
     * App Relógio do celular, na tela inicial dele.
     * Descobre qual app responde a "mostrar alarmes" e abre esse app normalmente;
     * se não achar, usa o próprio "mostrar alarmes".
     */
    fun clock(context: Context): Intent {
        val showAlarms = Intent(AlarmClock.ACTION_SHOW_ALARMS)
        val clockPackage = context.packageManager.resolveActivity(showAlarms, 0)?.activityInfo?.packageName
        val launch = clockPackage?.let { context.packageManager.getLaunchIntentForPackage(it) }
        return (launch ?: showAlarms).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    /** App Agenda, aberto no dia de hoje. */
    fun calendar(): Intent = Intent(
        Intent.ACTION_VIEW,
        CalendarContract.CONTENT_URI.buildUpon()
            .appendPath("time")
            .appendPath(System.currentTimeMillis().toString())
            .build(),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
