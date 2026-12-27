package com.quare.bibleplanner.windows.bridge.screen.verses

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface DeleteColorEvent {
    @Serializable
    @SerialName("delete")
    data class Delete(
        val keepsHighlights: Boolean,
    ) : DeleteColorEvent

    @Serializable
    @SerialName("cancel")
    data object Cancel : DeleteColorEvent
}
