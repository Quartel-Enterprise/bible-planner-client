package com.quare.bibleplanner.windows.bridge.screen.dialog

import kotlinx.datetime.LocalDate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface StartDateEvent {
    @Serializable
    @SerialName("save")
    data class Save(
        val date: LocalDate,
    ) : StartDateEvent

    @Serializable
    @SerialName("cancel")
    data object Cancel : StartDateEvent
}
