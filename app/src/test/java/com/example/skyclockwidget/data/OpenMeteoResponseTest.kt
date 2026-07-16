package com.example.skyclockwidget.data

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class OpenMeteoResponseTest {

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(OpenMeteoResponse::class.java)

    @Test
    fun parsesFixtureJson() {
        val json = """
            {
              "latitude": 45.5152,
              "longitude": -122.6784,
              "current": {
                "temperature_2m": 72.5,
                "weather_code": 0
              },
              "daily": {
                "sunrise": ["2026-07-15T05:42:00-07:00"],
                "sunset": ["2026-07-15T20:55:00-07:00"]
              }
            }
        """.trimIndent()

        val response = adapter.fromJson(json)
        assertNotNull(response)
        assertEquals(72.5f, response!!.current!!.temperature2m)
        assertEquals(0, response.current!!.weatherCode)
        assertEquals("2026-07-15T05:42:00-07:00", response.daily!!.sunrise!!.first())
        assertEquals("2026-07-15T20:55:00-07:00", response.daily!!.sunset!!.first())
    }
}
