package com.quare.bibleplanner.windows.bridge.screen.reminder

import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable

@Serializable
internal data class ReadingReminderState(
    val isOn: Boolean,
    val time: LocalTime,
    val isBlocked: Boolean,
)
