package com.example.skyclockwidget.data

import com.squareup.moshi.Json
import retrofit2.http.GET
import retrofit2.http.Query

interface OpenMeteoApi {
    @GET("v1/forecast")
    suspend fun forecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,weather_code",
        @Query("daily") daily: String = "sunrise,sunset",
        @Query("temperature_unit") temperatureUnit: String = "fahrenheit",
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 1,
    ): OpenMeteoResponse
}

data class OpenMeteoResponse(
    val latitude: Double? = null,
    val longitude: Double? = null,
    val current: OpenMeteoCurrent? = null,
    val daily: OpenMeteoDaily? = null,
)

data class OpenMeteoCurrent(
    @Json(name = "temperature_2m") val temperature2m: Float? = null,
    @Json(name = "weather_code") val weatherCode: Int? = null,
)

data class OpenMeteoDaily(
    val sunrise: List<String>? = null,
    val sunset: List<String>? = null,
)
