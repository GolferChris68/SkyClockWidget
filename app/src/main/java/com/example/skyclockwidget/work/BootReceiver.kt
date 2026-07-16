package com.example.skyclockwidget.work

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.skyclockwidget.data.WidgetStateStore

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        WidgetUpdateScheduler.ensurePeriodic(context)
        WidgetUpdateScheduler.enqueueImmediate(context)
        val state = WidgetStateStore(context).load()
        if (state != null) {
            SunsetSunriseScheduler.schedule(context, state)
        }
    }
}
