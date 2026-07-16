package com.example.skyclockwidget.work

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.skyclockwidget.data.WidgetState
import com.example.skyclockwidget.domain.NightModeResolver
import java.time.ZoneId
import java.time.ZonedDateTime

class SunsetSunriseReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        WidgetUpdateScheduler.enqueueImmediate(context)
    }
}

object SunsetSunriseScheduler {
    const val ACTION_SUNRISE_SUNSET = "com.example.skyclockwidget.ACTION_SUNRISE_SUNSET"
    const val ACTION_MIDNIGHT = "com.example.skyclockwidget.ACTION_MIDNIGHT"

    private const val REQ_SUNRISE = 1001
    private const val REQ_SUNSET = 1002
    private const val REQ_MIDNIGHT = 1003

    private val resolver = NightModeResolver()

    fun schedule(context: Context, state: WidgetState) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = ZonedDateTime.now()

        scheduleAt(context, alarmManager, REQ_SUNRISE, resolver.parseIso(state.sunriseIso), now)
        scheduleAt(context, alarmManager, REQ_SUNSET, resolver.parseIso(state.sunsetIso), now)
        scheduleMidnight(context, alarmManager, now)
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        listOf(REQ_SUNRISE, REQ_SUNSET, REQ_MIDNIGHT).forEach { req ->
            alarmManager.cancel(pendingIntent(context, req, ACTION_SUNRISE_SUNSET))
        }
        alarmManager.cancel(pendingIntent(context, REQ_MIDNIGHT, ACTION_MIDNIGHT))
    }

    private fun scheduleMidnight(
        context: Context,
        alarmManager: AlarmManager,
        now: ZonedDateTime,
    ) {
        val nextMidnight = now.toLocalDate().plusDays(1)
            .atStartOfDay(ZoneId.systemDefault())
        scheduleAt(context, alarmManager, REQ_MIDNIGHT, nextMidnight, now, ACTION_MIDNIGHT)
    }

    private fun scheduleAt(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        target: ZonedDateTime?,
        now: ZonedDateTime,
        action: String = ACTION_SUNRISE_SUNSET,
    ) {
        if (target == null) return
        var trigger = target
        if (!trigger.isAfter(now)) {
            // Roll to next day if already passed (e.g. after sunset, next sunrise is tomorrow).
            trigger = trigger.plusDays(1)
        }
        val triggerMs = trigger.toInstant().toEpochMilli()
        val pi = pendingIntent(context, requestCode, action)
        try {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
        } catch (_: SecurityException) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerMs, pi)
        }
    }

    private fun pendingIntent(context: Context, requestCode: Int, action: String): PendingIntent {
        val intent = Intent(context, SunsetSunriseReceiver::class.java).setAction(action)
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
