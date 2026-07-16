package com.example.skyclockwidget.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import com.example.skyclockwidget.R
import com.example.skyclockwidget.data.WidgetState
import com.example.skyclockwidget.domain.SkyBackgroundMapper
import com.example.skyclockwidget.domain.SkyBackgroundStyle
import java.time.ZonedDateTime

object WidgetRenderer {

    private val backgroundMapper = SkyBackgroundMapper()

    fun buildRemoteViews(context: Context, state: WidgetState): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_sky_clock)
        val style = resolveBackgroundStyle(state)

        views.setImageViewBitmap(
            R.id.widget_background,
            WidgetGradientBitmap.create(context, style)
        )

        val primaryColor = ContextCompat.getColor(
            context,
            if (style.useLightText) R.color.widget_text_primary_light else R.color.widget_text_primary
        )
        val secondaryColor = ContextCompat.getColor(
            context,
            if (style.useLightText) R.color.widget_text_secondary_light else R.color.widget_text_secondary
        )
        val iconTint = ContextCompat.getColor(
            context,
            if (style.useLightText) R.color.widget_icon_tint_light else R.color.widget_icon_tint
        )

        views.setTextColor(R.id.widget_time, primaryColor)
        views.setTextColor(R.id.widget_temperature, primaryColor)
        views.setTextColor(R.id.widget_date, secondaryColor)
        views.setTextColor(R.id.widget_location_condition, secondaryColor)

        val tempText = state.temperatureF?.let { "${it.toInt()}°F" }
            ?: context.getString(R.string.placeholder_temp)
        views.setTextViewText(R.id.widget_temperature, tempText)

        val locationLine = buildString {
            append(state.locationLabel)
            append(" · ")
            append(state.conditionLabel)
            if (state.isStale) append(" ·")
        }
        views.setTextViewText(R.id.widget_location_condition, locationLine)

        val iconRes = resolveIconRes(context, state.iconResName)
        views.setImageViewBitmap(
            R.id.widget_condition_icon,
            tintedIconBitmap(context, iconRes, iconTint)
        )

        return views
    }

    fun updateAll(context: Context, state: WidgetState) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(
            ComponentName(context, SkyClockWidgetProvider::class.java)
        )
        if (ids.isEmpty()) return
        val views = buildRemoteViews(context, state)
        ids.forEach { id -> manager.updateAppWidget(id, views) }
    }

    fun resolveIconRes(context: Context, iconResName: String): Int {
        val id = context.resources.getIdentifier(
            iconResName,
            "drawable",
            context.packageName
        )
        return if (id != 0) id else R.drawable.ic_clear_day
    }

    private fun resolveBackgroundStyle(state: WidgetState): SkyBackgroundStyle {
        if (state.backgroundTopColor != null && state.backgroundBottomColor != null) {
            return SkyBackgroundStyle(
                topColor = state.backgroundTopColor,
                bottomColor = state.backgroundBottomColor,
                scrimColor = state.backgroundScrimColor,
                useLightText = state.useLightText,
            )
        }

        if (state.conditionCode == null && state.temperatureF == null) {
            return backgroundMapper.fallback()
        }

        return backgroundMapper.map(
            conditionCode = state.conditionCode,
            temperatureF = state.temperatureF,
            isNight = state.isNight,
            sunriseIso = state.sunriseIso,
            sunsetIso = state.sunsetIso,
            now = ZonedDateTime.now(),
        )
    }

    private fun tintedIconBitmap(context: Context, drawableRes: Int, tintColor: Int): Bitmap {
        val drawable = ContextCompat.getDrawable(context, drawableRes)?.mutate()
            ?: return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        DrawableCompat.setTint(drawable, tintColor)

        val size = context.resources.getDimensionPixelSize(R.dimen.widget_icon_size)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        return bitmap
    }
}
