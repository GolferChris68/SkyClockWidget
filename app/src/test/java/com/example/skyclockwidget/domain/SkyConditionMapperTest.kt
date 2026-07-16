package com.example.skyclockwidget.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SkyConditionMapperTest {

    private val mapper = SkyConditionMapper()

    @Test
    fun clear_day() {
        val display = mapper.map(0, isNight = false)
        assertEquals("Clear", display.label)
        assertEquals("ic_clear_day", display.iconResName)
    }

    @Test
    fun clear_night() {
        val display = mapper.map(0, isNight = true)
        assertEquals("Clear night", display.label)
        assertEquals("ic_clear_night", display.iconResName)
    }

    @Test
    fun partlyCloudy_night() {
        val display = mapper.map(2, isNight = true)
        assertEquals("Partly cloudy night", display.label)
        assertEquals("ic_partly_cloudy_night", display.iconResName)
    }

    @Test
    fun overcast_night_label() {
        val display = mapper.map(3, isNight = true)
        assertEquals("Cloudy night", display.label)
        assertEquals("ic_cloudy", display.iconResName)
    }

    @Test
    fun rain_code() {
        val display = mapper.map(61, isNight = false)
        assertEquals("Rain", display.label)
        assertEquals("ic_rain", display.iconResName)
    }
}
