package com.quare.bibleplanner.windows.bridge.screen.verses

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface VerseSelectionAction {
    @Serializable
    @SerialName("copy")
    data class Copy(
        val text: String,
    ) : VerseSelectionAction
}
