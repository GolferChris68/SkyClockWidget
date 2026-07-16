package com.example.skyclockwidget.domain

enum class ConditionGroup {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    DRIZZLE,
    RAIN,
    SNOW,
    THUNDER,
    ;

    companion object {
        fun fromCode(code: Int?): ConditionGroup {
            return when (code) {
                null -> CLEAR
                0 -> CLEAR
                1, 2 -> PARTLY_CLOUDY
                3 -> CLOUDY
                45, 48 -> FOG
                in 51..57 -> DRIZZLE
                in 61..67, in 80..82 -> RAIN
                in 71..77, in 85..86 -> SNOW
                in 95..99 -> THUNDER
                else -> CLOUDY
            }
        }
    }
}
