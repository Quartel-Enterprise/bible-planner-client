package com.quare.bibleplanner.windows.bridge.screen.day

import kotlinx.datetime.LocalDate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface DayEvent {
    @Serializable
    @SerialName("togglePassageRead")
    data class TogglePassageRead(
        val index: Int,
    ) : DayEvent

    @Serializable
    @SerialName("openPassage")
    data class OpenPassage(
        val index: Int,
    ) : DayEvent

    @Serializable
    @SerialName("toggleDayRead")
    data object ToggleDayRead : DayEvent

    @Serializable
    @SerialName("editDate")
    data object EditDate : DayEvent

    @Serializable
    @SerialName("dismissDate")
    data object DismissDate : DayEvent

    // Why: the app edits the date and the time in one form, which the ViewModel takes as two steps.
    @Serializable
    @SerialName("saveDate")
    data class SaveDate(
        val date: LocalDate,
        val hour: Int,
        val minute: Int,
    ) : DayEvent

    @Serializable
    @SerialName("changeNotes")
    data class ChangeNotes(
        val notes: String,
    ) : DayEvent

    @Serializable
    @SerialName("focusNotes")
    data object FocusNotes : DayEvent

    @Serializable
    @SerialName("clearNotes")
    data object ClearNotes : DayEvent

    @Serializable
    @SerialName("askAi")
    data object AskAi : DayEvent

    @Serializable
    @SerialName("back")
    data object Back : DayEvent
}
