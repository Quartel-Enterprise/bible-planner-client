package com.quare.bibleplanner.windows.bridge.screen.verses

import kotlinx.serialization.Serializable

/*
 * Why: the hue goes from 0 to 360, the saturation is always the same one, from 0 to 100, and the lightness goes between
 * the two the card's text reads over.
 */
@Serializable
internal data class CardCustomColorState(
    val hue: Int,
    val saturation: Int,
    val lightness: Int,
    val lowestLightness: Int,
    val highestLightness: Int,
    val isSelected: Boolean,
    val isPickerOpen: Boolean,
)
