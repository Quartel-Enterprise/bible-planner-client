package com.quare.bibleplanner.windows.bridge.screen.verses

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface VerseSelectionEvent {
    @Serializable
    @SerialName("close")
    data object Close : VerseSelectionEvent

    @Serializable
    @SerialName("selectWholeVerses")
    data object SelectWholeVerses : VerseSelectionEvent

    @Serializable
    @SerialName("highlight")
    data class Highlight(
        val colorKey: String,
    ) : VerseSelectionEvent

    @Serializable
    @SerialName("toggleSaved")
    data object ToggleSaved : VerseSelectionEvent

    @Serializable
    @SerialName("openNote")
    data object OpenNote : VerseSelectionEvent

    @Serializable
    @SerialName("share")
    data object Share : VerseSelectionEvent

    @Serializable
    @SerialName("copy")
    data object Copy : VerseSelectionEvent
}
