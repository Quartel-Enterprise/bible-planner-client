package com.quare.bibleplanner.windows.bridge.screen.reader

import com.quare.bibleplanner.core.model.font.ReaderFont
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface AppearanceEvent {
    @Serializable
    @SerialName("changeFontSize")
    data class ChangeFontSize(
        val fontSize: Float,
    ) : AppearanceEvent

    @Serializable
    @SerialName("commitFontSize")
    data class CommitFontSize(
        val fontSize: Float,
    ) : AppearanceEvent

    @Serializable
    @SerialName("selectFont")
    data class SelectFont(
        val font: ReaderFont,
    ) : AppearanceEvent

    @Serializable
    @SerialName("setVerticalReading")
    data class SetVerticalReading(
        val isEnabled: Boolean,
    ) : AppearanceEvent

    @Serializable
    @SerialName("setRuler")
    data class SetRuler(
        val isEnabled: Boolean,
    ) : AppearanceEvent

    @Serializable
    @SerialName("dismiss")
    data object Dismiss : AppearanceEvent

    @Serializable
    @SerialName("setNoteIcon")
    data class SetNoteIcon(
        val isEnabled: Boolean,
    ) : AppearanceEvent
}
