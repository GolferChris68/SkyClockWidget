package com.example.skyclockwidget.domain

import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/**
 * Night if now is before sunrise or at/after sunset (location-local times from Open-Meteo).
 */
class NightModeResolver {
    fun isNight(
        now: ZonedDateTime,
        sunriseIso: String?,
        sunsetIso: String?,
    ): Boolean {
        val sunrise = parseIso(sunriseIso) ?: return false
        val sunset = parseIso(sunsetIso) ?: return false
        return now.isBefore(sunrise) || !now.isBefore(sunset)
    }

    fun parseIso(value: String?): ZonedDateTime? {
        if (value.isNullOrBlank()) return null
        return try {
            ZonedDateTime.parse(value, DateTimeFormatter.ISO_DATE_TIME)
        } catch (_: DateTimeParseException) {
            try {
                ZonedDateTime.parse(value)
            } catch (_: DateTimeParseException) {
                null
            }
        }
    }
}
