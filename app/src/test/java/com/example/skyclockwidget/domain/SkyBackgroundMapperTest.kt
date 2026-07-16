package com.example.skyclockwidget.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZonedDateTime

class SkyBackgroundMapperTest {

    private val mapper = SkyBackgroundMapper()

    private val sunrise = "2026-07-15T06:30:00-07:00"
    private val sunset = "2026-07-15T20:15:00-07:00"

    @Test
    fun clearDay_usesDayClearPalette() {
        val now = ZonedDateTime.parse("2026-07-15T12:00:00-07:00")
        val style = mapper.map(
            conditionCode = 0,
            temperatureF = 72f,
            isNight = false,
            sunriseIso = sunrise,
            sunsetIso = sunset,
            now = now,
        )
        assertEquals(SkyBackgroundMapper.DAY_CLEAR_TOP, style.topColor)
        assertEquals(SkyBackgroundMapper.DAY_CLEAR_BOTTOM, style.bottomColor)
        assertFalse(style.useLightText)
    }

    @Test
    fun clearNight_usesNightPaletteAndLightText() {
        val now = ZonedDateTime.parse("2026-07-15T22:00:00-07:00")
        val style = mapper.map(
            conditionCode = 0,
            temperatureF = 55f,
            isNight = true,
            sunriseIso = sunrise,
            sunsetIso = sunset,
            now = now,
        )
        assertEquals(SkyBackgroundMapper.NIGHT_CLEAR_TOP, style.topColor)
        assertEquals(SkyBackgroundMapper.NIGHT_CLEAR_BOTTOM, style.bottomColor)
        assertTrue(style.useLightText)
    }

    @Test
    fun dawn_overridesConditionGroup() {
        val now = ZonedDateTime.parse("2026-07-15T06:00:00-07:00")
        val style = mapper.map(
            conditionCode = 61,
            temperatureF = 60f,
            isNight = false,
            sunriseIso = sunrise,
            sunsetIso = sunset,
            now = now,
        )
        assertEquals(SkyBackgroundMapper.DAWN_TOP, style.topColor)
        assertEquals(SkyBackgroundMapper.DAWN_BOTTOM, style.bottomColor)
    }

    @Test
    fun rainDay_usesRainPalette() {
        val now = ZonedDateTime.parse("2026-07-15T12:00:00-07:00")
        val style = mapper.map(
            conditionCode = 61,
            temperatureF = 60f,
            isNight = false,
            sunriseIso = sunrise,
            sunsetIso = sunset,
            now = now,
        )
        assertEquals(SkyBackgroundMapper.DAY_RAIN_TOP, style.topColor)
        assertEquals(SkyBackgroundMapper.DAY_RAIN_BOTTOM, style.bottomColor)
    }

    @Test
    fun hotTemperature_shiftsBottomStop() {
        val now = ZonedDateTime.parse("2026-07-15T12:00:00-07:00")
        val mild = mapper.map(0, 70f, false, sunrise, sunset, now)
        val hot = mapper.map(0, 90f, false, sunrise, sunset, now)
        assertTrue(hot.bottomColor != mild.bottomColor)
    }

    @Test
    fun coldTemperature_shiftsBottomStop() {
        val now = ZonedDateTime.parse("2026-07-15T12:00:00-07:00")
        val mild = mapper.map(0, 60f, false, sunrise, sunset, now)
        val cold = mapper.map(0, 30f, false, sunrise, sunset, now)
        assertTrue(cold.bottomColor != mild.bottomColor)
    }

    @Test
    fun fallback_hasNeutralColorsAndDarkText() {
        val style = mapper.fallback()
        assertEquals(SkyBackgroundMapper.FALLBACK_TOP, style.topColor)
        assertFalse(style.useLightText)
    }
}
