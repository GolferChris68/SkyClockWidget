package com.example.skyclockwidget.domain

import java.time.ZonedDateTime

enum class TimeOfDayBucket {
    DAWN,
    DAY,
    DUSK,
    NIGHT,
}

class TimeOfDayResolver(
    private val nightModeResolver: NightModeResolver = NightModeResolver(),
) {
    fun resolve(
        now: ZonedDateTime,
        sunriseIso: String?,
        sunsetIso: String?,
    ): TimeOfDayBucket {
        val sunrise = nightModeResolver.parseIso(sunriseIso)
        val sunset = nightModeResolver.parseIso(sunsetIso)

        if (sunrise == null || sunset == null) {
            return bucketFromLocalClock(now)
        }

        val dawnStart = sunrise.minusMinutes(45)
        val duskStart = sunset.minusMinutes(45)

        return when {
            !now.isBefore(sunset) -> TimeOfDayBucket.NIGHT
            !now.isBefore(duskStart) -> TimeOfDayBucket.DUSK
            !now.isBefore(sunrise) -> TimeOfDayBucket.DAY
            !now.isBefore(dawnStart) -> TimeOfDayBucket.DAWN
            else -> TimeOfDayBucket.NIGHT
        }
    }

    /** Approximate day/night when sunrise/sunset are unavailable (e.g. stale API). */
    private fun bucketFromLocalClock(now: ZonedDateTime): TimeOfDayBucket {
        return when (now.hour) {
            in 6..19 -> TimeOfDayBucket.DAY
            else -> TimeOfDayBucket.NIGHT
        }
    }
}
