package com.nothing.nothingpomodoro.model

import kotlinx.serialization.Serializable

@Serializable
enum class TimerMode {
    ACTIVITY,
    SHORT_BREAK,
    REST
}
