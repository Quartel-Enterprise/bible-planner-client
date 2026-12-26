package com.quare.bibleplanner.windows.bridge.screen.reader

import com.quare.bibleplanner.core.model.font.ReaderFont
import kotlinx.serialization.Serializable

// Why: the font sizes go from minFontSize to maxFontSize in steps of fontSizeStep, and fonts come in the order to show.
@Serializable
internal data class AppearanceState(
    val settings: ReaderSettingsState,
    val minFontSize: Float,
    val maxFontSize: Float,
    val fontSizeStep: Float,
    val fonts: List<ReaderFont>,
)
