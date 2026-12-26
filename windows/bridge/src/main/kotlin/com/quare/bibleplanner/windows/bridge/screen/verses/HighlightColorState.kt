package com.quare.bibleplanner.windows.bridge.screen.verses

import kotlinx.serialization.Serializable

/*
 * Why: key is what the app sends back. A preset is drawn by its key; a custom color has its hue from 0 to 360 and its
 * saturation and lightness from 0 to 100, so C# never reads the key's own format.
 */
@Serializable
internal data class HighlightColorState(
    val key: String,
    val hue: Int?,
    val saturation: Int?,
    val lightness: Int?,
)
