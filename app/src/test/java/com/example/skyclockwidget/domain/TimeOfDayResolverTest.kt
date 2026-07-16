package com.example.skyclockwidget.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZonedDateTime

class TimeOfDayResolverTest {

    private val resolver = TimeOfDayResolver()

    private val sunrise = "2026-07-15T06:30:00-07:00"
    private val sunset = "2026-07-15T20:15:00-07:00"

    @Test
    fun beforeDawnWindow_isNight() {
        val now = ZonedDateTime.parse("2026-07-15T05:00:00-07:00")
        assertEquals(TimeOfDayBucket.NIGHT, resolver.resolve(now, sunrise, sunset))
    }

    @Test
    fun dawnWindow_isDawn() {
        val now = ZonedDateTime.parse("2026-07-15T06:00:00-07:00")
        assertEquals(TimeOfDayBucket.DAWN, resolver.resolve(now, sunrise, sunset))
    }

    @Test
    fun midday_isDay() {
        val now = ZonedDateTime.parse("2026-07-15T12:00:00-07:00")
        assertEquals(TimeOfDayBucket.DAY, resolver.resolve(now, sunrise, sunset))
    }

    @Test
    fun duskWindow_isDusk() {
        val now = ZonedDateTime.parse("2026-07-15T19:45:00-07:00")
        assertEquals(TimeOfDayBucket.DUSK, resolver.resolve(now, sunrise, sunset))
    }

    @Test
    fun afterSunset_isNight() {
        val now = ZonedDateTime.parse("2026-07-15T21:00:00-07:00")
        assertEquals(TimeOfDayBucket.NIGHT, resolver.resolve(now, sunrise, sunset))
    }

    @Test
    fun missingSunTimes_fallsBackToNightFlag() {
        val night = ZonedDateTime.parse("2026-07-15T23:00:00-07:00")
        assertEquals(TimeOfDayBucket.NIGHT, resolver.resolve(night, null, null))
        val day = ZonedDateTime.parse("2026-07-15T12:00:00-07:00")
        assertEquals(TimeOfDayBucket.DAY, resolver.resolve(day, null, null))
    }
}
