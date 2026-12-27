package com.quare.bibleplanner.windows.bridge.screen.verses

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface DeleteColorAction {
    @Serializable
    @SerialName("deleted")
    data class Deleted(
        val keptHighlights: Boolean,
    ) : DeleteColorAction
}
