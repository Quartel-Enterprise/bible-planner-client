package com.quare.bibleplanner.windows.bridge.screen.annotations

import com.quare.bibleplanner.windows.bridge.screen.verses.HighlightColorState
import kotlinx.serialization.Serializable

@Serializable
internal data class ColorFilterState(
    val color: HighlightColorState,
    val count: Int,
    val isSelected: Boolean,
)
