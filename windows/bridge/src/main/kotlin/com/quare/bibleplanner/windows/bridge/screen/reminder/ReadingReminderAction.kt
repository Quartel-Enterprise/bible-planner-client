package com.quare.bibleplanner.windows.bridge.screen.reminder

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface ReadingReminderAction {
    @Serializable
    @SerialName("openSettings")
    data object OpenSettings : ReadingReminderAction
}
