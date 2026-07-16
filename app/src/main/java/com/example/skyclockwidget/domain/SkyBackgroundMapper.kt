package com.example.skyclockwidget.domain

import java.time.ZonedDateTime

/**
 * Maps time of day, sky condition, and temperature to a subtle vertical gradient palette.
 */
class SkyBackgroundMapper(
    private val timeOfDayResolver: TimeOfDayResolver = TimeOfDayResolver(),
) {
    fun map(
        conditionCode: Int?,
        temperatureF: Float?,
        isNight: Boolean,
        sunriseIso: String?,
        sunsetIso: String?,
        now: ZonedDateTime = ZonedDateTime.now(),
    ): SkyBackgroundStyle {
        if (conditionCode == null && temperatureF == null) {
            return fallback()
        }

        val bucket = timeOfDayResolver.resolve(now, sunriseIso, sunsetIso)
        val group = ConditionGroup.fromCode(conditionCode)
        val (top, bottom) = baseGradient(bucket, group)
        val adjustedBottom = applyTemperatureShift(bottom, temperatureF)
        val scrim = scrimFor(bucket, isNight)
        val avgLuminance = averageLuminance(top, adjustedBottom, scrim)
        val useLightText = avgLuminance < LUMINANCE_THRESHOLD

        return SkyBackgroundStyle(
            topColor = top,
            bottomColor = adjustedBottom,
            scrimColor = scrim,
            useLightText = useLightText,
        )
    }

    fun fallback(): SkyBackgroundStyle {
        return SkyBackgroundStyle(
            topColor = FALLBACK_TOP,
            bottomColor = FALLBACK_BOTTOM,
            scrimColor = argb(20, 255, 255, 255),
            useLightText = false,
        )
    }

    private fun baseGradient(
        bucket: TimeOfDayBucket,
        group: ConditionGroup,
    ): Pair<Int, Int> {
        return when (bucket) {
            TimeOfDayBucket.DAWN -> DAWN_TOP to DAWN_BOTTOM
            TimeOfDayBucket.DUSK -> DUSK_TOP to DUSK_BOTTOM
            TimeOfDayBucket.NIGHT -> nightGradient(group)
            TimeOfDayBucket.DAY -> dayGradient(group)
        }
    }

    private fun dayGradient(group: ConditionGroup): Pair<Int, Int> {
        return when (group) {
            ConditionGroup.CLEAR -> DAY_CLEAR_TOP to DAY_CLEAR_BOTTOM
            ConditionGroup.PARTLY_CLOUDY -> DAY_PARTLY_TOP to DAY_PARTLY_BOTTOM
            ConditionGroup.CLOUDY -> DAY_CLOUDY_TOP to DAY_CLOUDY_BOTTOM
            ConditionGroup.FOG -> DAY_FOG_TOP to DAY_FOG_BOTTOM
            ConditionGroup.DRIZZLE -> DAY_DRIZZLE_TOP to DAY_DRIZZLE_BOTTOM
            ConditionGroup.RAIN -> DAY_RAIN_TOP to DAY_RAIN_BOTTOM
            ConditionGroup.SNOW -> DAY_SNOW_TOP to DAY_SNOW_BOTTOM
            ConditionGroup.THUNDER -> DAY_THUNDER_TOP to DAY_THUNDER_BOTTOM
        }
    }

    private fun nightGradient(group: ConditionGroup): Pair<Int, Int> {
        return when (group) {
            ConditionGroup.CLEAR -> NIGHT_CLEAR_TOP to NIGHT_CLEAR_BOTTOM
            ConditionGroup.PARTLY_CLOUDY -> NIGHT_PARTLY_TOP to NIGHT_PARTLY_BOTTOM
            ConditionGroup.CLOUDY -> NIGHT_CLOUDY_TOP to NIGHT_CLOUDY_BOTTOM
            ConditionGroup.FOG -> NIGHT_FOG_TOP to NIGHT_FOG_BOTTOM
            ConditionGroup.DRIZZLE, ConditionGroup.RAIN -> NIGHT_RAIN_TOP to NIGHT_RAIN_BOTTOM
            ConditionGroup.SNOW -> NIGHT_SNOW_TOP to NIGHT_SNOW_BOTTOM
            ConditionGroup.THUNDER -> NIGHT_THUNDER_TOP to NIGHT_THUNDER_BOTTOM
        }
    }

    private fun applyTemperatureShift(bottomColor: Int, temperatureF: Float?): Int {
        if (temperatureF == null) return bottomColor
        val target = when {
            temperatureF < 45f -> TEMP_COLD
            temperatureF >= 85f -> TEMP_HOT
            temperatureF >= 75f -> TEMP_WARM
            else -> return bottomColor
        }
        return blendColors(bottomColor, target, TEMPERATURE_SHIFT_FRACTION)
    }

    private fun scrimFor(bucket: TimeOfDayBucket, isNight: Boolean): Int {
        return when (bucket) {
            TimeOfDayBucket.DUSK, TimeOfDayBucket.NIGHT -> argb(31, 0, 0, 0)
            else -> if (isNight) argb(31, 0, 0, 0) else argb(20, 255, 255, 255)
        }
    }

    private fun averageLuminance(top: Int, bottom: Int, scrim: Int): Double {
        val mid = blendColors(top, bottom, 0.5f)
        val withScrim = blendColors(mid, scrim, alpha(scrim) / 255f)
        return luminance(withScrim)
    }

    private fun luminance(color: Int): Double {
        val r = red(color) / 255.0
        val g = green(color) / 255.0
        val b = blue(color) / 255.0
        return 0.299 * r + 0.587 * g + 0.114 * b
    }

    private fun blendColors(from: Int, to: Int, fraction: Float): Int {
        val f = fraction.coerceIn(0f, 1f)
        val inv = 1f - f
        return argb(
            (alpha(from) * inv + alpha(to) * f).toInt().coerceIn(0, 255),
            (red(from) * inv + red(to) * f).toInt().coerceIn(0, 255),
            (green(from) * inv + green(to) * f).toInt().coerceIn(0, 255),
            (blue(from) * inv + blue(to) * f).toInt().coerceIn(0, 255),
        )
    }

    private fun argb(a: Int, r: Int, g: Int, b: Int): Int {
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun alpha(color: Int): Int = (color ushr 24) and 0xFF
    private fun red(color: Int): Int = (color ushr 16) and 0xFF
    private fun green(color: Int): Int = (color ushr 8) and 0xFF
    private fun blue(color: Int): Int = color and 0xFF

    companion object {
        const val LUMINANCE_THRESHOLD = 0.45
        const val TEMPERATURE_SHIFT_FRACTION = 0.08f

        val FALLBACK_TOP = 0xD9F5F5F5.toInt()
        val FALLBACK_BOTTOM = 0xD9EEEEEE.toInt()
        val TEMP_COLD = 0xFFD8E8F0.toInt()
        val TEMP_WARM = 0xFFF0E6D2.toInt()
        val TEMP_HOT = 0xFFF5DCC8.toInt()

        val DAWN_TOP = 0x99E8B4A0.toInt()
        val DAWN_BOTTOM = 0x99D4C8E8.toInt()
        val DUSK_TOP = 0x99D4845A.toInt()
        val DUSK_BOTTOM = 0x994A3D6E.toInt()

        val DAY_CLEAR_TOP = 0x8CC8E8F0.toInt()
        val DAY_CLEAR_BOTTOM = 0xD9F2EDE4.toInt()
        val DAY_PARTLY_TOP = 0x8CA0B8D4.toInt()
        val DAY_PARTLY_BOTTOM = 0xD9E8E4DC.toInt()
        val DAY_CLOUDY_TOP = 0x8C90A0B0.toInt()
        val DAY_CLOUDY_BOTTOM = 0xD9D8D4CC.toInt()
        val DAY_FOG_TOP = 0x8CA8A8A8.toInt()
        val DAY_FOG_BOTTOM = 0xD9D0D0D0.toInt()
        val DAY_DRIZZLE_TOP = 0x8C8898A8.toInt()
        val DAY_DRIZZLE_BOTTOM = 0xD9C8CCD4.toInt()
        val DAY_RAIN_TOP = 0x8C788898.toInt()
        val DAY_RAIN_BOTTOM = 0xD9B8C0C8.toInt()
        val DAY_SNOW_TOP = 0x8CC0D0E0.toInt()
        val DAY_SNOW_BOTTOM = 0xD9E8EEF4.toInt()
        val DAY_THUNDER_TOP = 0x8C687888.toInt()
        val DAY_THUNDER_BOTTOM = 0xD9A0A8B0.toInt()

        val NIGHT_CLEAR_TOP = 0xB30E1A32.toInt()
        val NIGHT_CLEAR_BOTTOM = 0xB31E2A48.toInt()
        val NIGHT_PARTLY_TOP = 0xB3121E38.toInt()
        val NIGHT_PARTLY_BOTTOM = 0xB3283448.toInt()
        val NIGHT_CLOUDY_TOP = 0xB3182028.toInt()
        val NIGHT_CLOUDY_BOTTOM = 0xB3303840.toInt()
        val NIGHT_FOG_TOP = 0xB3202020.toInt()
        val NIGHT_FOG_BOTTOM = 0xB3383838.toInt()
        val NIGHT_RAIN_TOP = 0xB3182428.toInt()
        val NIGHT_RAIN_BOTTOM = 0xB3303840.toInt()
        val NIGHT_SNOW_TOP = 0xB3202830.toInt()
        val NIGHT_SNOW_BOTTOM = 0xB3384048.toInt()
        val NIGHT_THUNDER_TOP = 0xB3101820.toInt()
        val NIGHT_THUNDER_BOTTOM = 0xB3283038.toInt()
    }
}
