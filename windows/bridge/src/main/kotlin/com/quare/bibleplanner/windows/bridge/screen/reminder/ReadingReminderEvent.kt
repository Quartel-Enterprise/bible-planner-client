package com.quare.bibleplanner.windows.bridge.screen.reminder

import kotlinx.datetime.LocalTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface ReadingReminderEvent {
    @Serializable
    @SerialName("setOn")
    data class SetOn(
        val isOn: Boolean,
    ) : ReadingReminderEvent

    @Serializable
    @SerialName("setTime")
    data class SetTime(
        val time: LocalTime,
    ) : ReadingReminderEvent

    @Serializable
    @SerialName("openSettings")
    data object OpenSettings : ReadingReminderEvent

    // Why: the window is in front again, perhaps back from Windows' settings.
    @Serializable
    @SerialName("resume")
    data object Resume : ReadingReminderEvent

    @Serializable
    @SerialName("dismiss")
    data object Dismiss : ReadingReminderEvent
}
