package com.example.skyclockwidget.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZonedDateTime

class NightModeResolverTest {

    private val resolver = NightModeResolver()

    private val sunrise = "2026-07-15T06:30:00-07:00"
    private val sunset = "2026-07-15T20:15:00-07:00"

    @Test
    fun beforeSunrise_isNight() {
        val now = ZonedDateTime.parse("2026-07-15T05:00:00-07:00")
        assertTrue(resolver.isNight(now, sunrise, sunset))
    }

    @Test
    fun afterSunset_isNight() {
        val now = ZonedDateTime.parse("2026-07-15T21:00:00-07:00")
        assertTrue(resolver.isNight(now, sunrise, sunset))
    }

    @Test
    fun midday_isDay() {
        val now = ZonedDateTime.parse("2026-07-15T12:00:00-07:00")
        assertFalse(resolver.isNight(now, sunrise, sunset))
    }

    @Test
    fun exactlyAtSunset_isNight() {
        val now = ZonedDateTime.parse(sunset)
        assertTrue(resolver.isNight(now, sunrise, sunset))
    }

    @Test
    fun missingSunriseSunset_defaultsToDay() {
        val now = ZonedDateTime.parse("2026-07-15T23:00:00-07:00")
        assertFalse(resolver.isNight(now, null, null))
    }
}
