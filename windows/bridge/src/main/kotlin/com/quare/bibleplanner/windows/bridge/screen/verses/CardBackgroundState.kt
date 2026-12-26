package com.quare.bibleplanner.windows.bridge.screen.verses

import kotlinx.serialization.Serializable

@Serializable
internal data class CardBackgroundState(
    val key: String,
    val colors: CardColorsState,
    val isSelected: Boolean,
)
