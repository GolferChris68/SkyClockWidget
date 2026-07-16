package com.example.skyclockwidget.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.util.TypedValue
import com.example.skyclockwidget.domain.SkyBackgroundStyle

object WidgetGradientBitmap {

    private const val DEFAULT_WIDTH_PX = 800
    private const val DEFAULT_HEIGHT_PX = 400

    fun create(
        context: Context,
        style: SkyBackgroundStyle,
        widthPx: Int = DEFAULT_WIDTH_PX,
        heightPx: Int = DEFAULT_HEIGHT_PX,
    ): Bitmap {
        val cornerRadiusPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            16f,
            context.resources.displayMetrics,
        )

        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val rect = RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat())
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        paint.shader = LinearGradient(
            0f,
            0f,
            0f,
            heightPx.toFloat(),
            style.topColor,
            style.bottomColor,
            Shader.TileMode.CLAMP,
        )
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, paint)

        if (android.graphics.Color.alpha(style.scrimColor) > 0) {
            paint.shader = null
            paint.color = style.scrimColor
            canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, paint)
        }

        return bitmap
    }
}
