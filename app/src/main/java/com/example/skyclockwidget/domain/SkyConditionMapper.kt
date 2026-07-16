package com.example.skyclockwidget.domain

data class ConditionDisplay(
    val label: String,
    val iconResName: String,
)

/**
 * Maps WMO weather codes to labels and drawable resource names (day/night aware).
 */
class SkyConditionMapper {
    fun map(code: Int?, isNight: Boolean): ConditionDisplay {
        return when (code) {
            null -> ConditionDisplay("—", if (isNight) "ic_clear_night" else "ic_clear_day")
            0 -> if (isNight) {
                ConditionDisplay("Clear night", "ic_clear_night")
            } else {
                ConditionDisplay("Clear", "ic_clear_day")
            }
            1, 2 -> if (isNight) {
                ConditionDisplay("Partly cloudy night", "ic_partly_cloudy_night")
            } else {
                ConditionDisplay("Partly cloudy", "ic_partly_cloudy_day")
            }
            3 -> ConditionDisplay(
                if (isNight) "Cloudy night" else "Cloudy",
                "ic_cloudy"
            )
            45, 48 -> ConditionDisplay("Fog", "ic_fog")
            in 51..57 -> ConditionDisplay("Drizzle", "ic_drizzle")
            in 61..67 -> ConditionDisplay("Rain", "ic_rain")
            in 71..77 -> ConditionDisplay("Snow", "ic_snow")
            in 80..82 -> ConditionDisplay("Showers", "ic_showers")
            in 85..86 -> ConditionDisplay("Snow showers", "ic_snow")
            in 95..99 -> ConditionDisplay("Thunderstorm", "ic_thunder")
            else -> ConditionDisplay(
                if (isNight) "Cloudy night" else "Cloudy",
                "ic_cloudy"
            )
        }
    }
}
