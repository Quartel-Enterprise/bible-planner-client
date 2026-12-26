package com.quare.bibleplanner.windows.bridge.screen.verses

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface VerseNoteEvent {
    @Serializable
    @SerialName("changeText")
    data class ChangeText(
        val text: String,
    ) : VerseNoteEvent

    @Serializable
    @SerialName("save")
    data object Save : VerseNoteEvent

    @Serializable
    @SerialName("delete")
    data object Delete : VerseNoteEvent

    @Serializable
    @SerialName("confirmDelete")
    data object ConfirmDelete : VerseNoteEvent

    @Serializable
    @SerialName("cancelDelete")
    data object CancelDelete : VerseNoteEvent

    @Serializable
    @SerialName("dismiss")
    data object Dismiss : VerseNoteEvent
}
