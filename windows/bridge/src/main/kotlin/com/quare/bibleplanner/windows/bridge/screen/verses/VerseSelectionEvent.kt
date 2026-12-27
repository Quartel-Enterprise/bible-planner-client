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
    @SerialName("openLockedColor")
    data object OpenLockedColor : VerseSelectionEvent

    @Serializable
    @SerialName("openPicker")
    data object OpenPicker : VerseSelectionEvent

    @Serializable
    @SerialName("changeColor")
    data class ChangeColor(
        val hue: Int,
        val saturation: Int,
        val lightness: Int,
    ) : VerseSelectionEvent

    @Serializable
    @SerialName("changeCode")
    data class ChangeCode(
        val code: String,
    ) : VerseSelectionEvent

    @Serializable
    @SerialName("applyColor")
    data object ApplyColor : VerseSelectionEvent

    @Serializable
    @SerialName("cancelPicker")
    data object CancelPicker : VerseSelectionEvent

    // Why: asks first, in a dialog of its own.
    @Serializable
    @SerialName("removeColor")
    data class RemoveColor(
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
