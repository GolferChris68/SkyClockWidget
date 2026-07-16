package com.example.skyclockwidget.data

/**
 * Cached widget presentation state. Time/date are rendered from device clock.
 */
data class WidgetState(
    val locationLabel: String,
    val temperatureF: Float?,
    val conditionCode: Int?,
    val conditionLabel: String,
    val iconResName: String,
    val isNight: Boolean,
    val sunriseIso: String?,
    val sunsetIso: String?,
    val latitude: Double?,
    val longitude: Double?,
    val lastUpdatedEpochMs: Long,
    val isStale: Boolean = false,
    val backgroundTopColor: Int? = null,
    val backgroundBottomColor: Int? = null,
    val backgroundScrimColor: Int = 0,
    val useLightText: Boolean = false,
) {
    companion object {
        fun placeholder(locationLabel: String = "Location unavailable"): WidgetState {
            return WidgetState(
                locationLabel = locationLabel,
                temperatureF = null,
                conditionCode = null,
                conditionLabel = "Waiting for location",
                iconResName = "ic_clear_day",
                isNight = false,
                sunriseIso = null,
                sunsetIso = null,
                latitude = null,
                longitude = null,
                lastUpdatedEpochMs = 0L,
                isStale = false,
            )
        }
    }
}
