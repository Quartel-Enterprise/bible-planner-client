package com.quare.bibleplanner.windows.bridge.screen.verses

import kotlinx.serialization.Serializable

// Why: ARGB values. The card's background goes from start, at its top left corner, to end.
@Serializable
internal data class CardColorsState(
    val start: Long,
    val end: Long,
    val text: Long,
    val subtitle: Long,
)
