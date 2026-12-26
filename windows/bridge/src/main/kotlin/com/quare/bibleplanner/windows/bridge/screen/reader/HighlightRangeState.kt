package com.quare.bibleplanner.windows.bridge.screen.reader

import com.quare.bibleplanner.windows.bridge.screen.verses.HighlightColorState
import kotlinx.serialization.Serializable

// Why: offsets into the verse's text, the end left out.
@Serializable
internal data class HighlightRangeState(
    val start: Int,
    val end: Int,
    val color: HighlightColorState,
)
