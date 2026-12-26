package com.quare.bibleplanner.windows.bridge.screen.reader

import com.quare.bibleplanner.core.model.font.ReaderFont
import kotlinx.serialization.Serializable

@Serializable
internal data class ReaderSettingsState(
    val fontSize: Float,
    val font: ReaderFont,
    val isVerticalReadingEnabled: Boolean,
    val isNoteIconEnabled: Boolean,
)
