package com.example.skyclockwidget.data

import android.content.Context
import android.content.SharedPreferences
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

class WidgetStateStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val moshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(WidgetState::class.java)

    fun save(state: WidgetState) {
        prefs.edit().putString(KEY_STATE, adapter.toJson(state)).apply()
    }

    fun load(): WidgetState? {
        val json = prefs.getString(KEY_STATE, null) ?: return null
        return runCatching { adapter.fromJson(json) }.getOrNull()
    }

    companion object {
        private const val PREFS_NAME = "sky_clock_widget"
        private const val KEY_STATE = "widget_state"
        const val STALE_THRESHOLD_MS = 2L * 60L * 60L * 1000L
    }
}
