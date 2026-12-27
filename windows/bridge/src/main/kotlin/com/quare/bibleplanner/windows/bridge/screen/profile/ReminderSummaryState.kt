package com.quare.bibleplanner.windows.bridge.screen.profile

import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable

@Serializable
internal data class ReminderSummaryState(
    val isOn: Boolean,
    val time: LocalTime,
)
