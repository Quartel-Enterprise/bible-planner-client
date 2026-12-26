package com.quare.bibleplanner.windows.bridge.screen.annotations

import com.quare.bibleplanner.windows.bridge.screen.verses.HighlightColorState
import kotlinx.serialization.Serializable

@Serializable
internal data class AnnotationPhraseState(
    val quote: String,
    val color: HighlightColorState,
)
