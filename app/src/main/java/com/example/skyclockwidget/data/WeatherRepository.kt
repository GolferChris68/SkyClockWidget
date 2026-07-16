package com.example.skyclockwidget.data

import com.example.skyclockwidget.domain.NightModeResolver
import com.example.skyclockwidget.domain.SkyBackgroundMapper
import com.example.skyclockwidget.domain.SkyConditionMapper
import java.time.ZonedDateTime

class WeatherRepository(
    private val api: OpenMeteoApi = OpenMeteoClient.api,
    private val nightModeResolver: NightModeResolver = NightModeResolver(),
    private val conditionMapper: SkyConditionMapper = SkyConditionMapper(),
    private val backgroundMapper: SkyBackgroundMapper = SkyBackgroundMapper(),
) {
    suspend fun fetchWidgetState(
        location: DeviceLocation,
        now: ZonedDateTime = ZonedDateTime.now(),
    ): WidgetState {
        val response = api.forecast(
            latitude = location.latitude,
            longitude = location.longitude,
        )
        val sunriseIso = response.daily?.sunrise?.firstOrNull()
        val sunsetIso = response.daily?.sunset?.firstOrNull()
        val isNight = nightModeResolver.isNight(now, sunriseIso, sunsetIso)
        val code = response.current?.weatherCode
        val temperatureF = response.current?.temperature2m
        val display = conditionMapper.map(code, isNight)
        val background = backgroundMapper.map(
            conditionCode = code,
            temperatureF = temperatureF,
            isNight = isNight,
            sunriseIso = sunriseIso,
            sunsetIso = sunsetIso,
            now = now,
        )

        return WidgetState(
            locationLabel = location.label,
            temperatureF = temperatureF,
            conditionCode = code,
            conditionLabel = display.label,
            iconResName = display.iconResName,
            isNight = isNight,
            sunriseIso = sunriseIso,
            sunsetIso = sunsetIso,
            latitude = location.latitude,
            longitude = location.longitude,
            lastUpdatedEpochMs = System.currentTimeMillis(),
            isStale = false,
            backgroundTopColor = background.topColor,
            backgroundBottomColor = background.bottomColor,
            backgroundScrimColor = background.scrimColor,
            useLightText = background.useLightText,
        )
    }
}
