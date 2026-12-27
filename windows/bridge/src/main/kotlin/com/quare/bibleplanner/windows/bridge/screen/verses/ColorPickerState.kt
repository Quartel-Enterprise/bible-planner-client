package com.quare.bibleplanner.windows.bridge.screen.verses

import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.CustomColorCodeError
import kotlinx.serialization.Serializable

/*
 * Why: the hue goes from 0 to 360, the saturation from 0 to 100 and the lightness between the two the text stays legible
 * over. code is as it was typed.
 */
@Serializable
internal data class ColorPickerState(
    val hue: Int,
    val saturation: Int,
    val lightness: Int,
    val lowestLightness: Int,
    val highestLightness: Int,
    val code: String,
    val codeError: CustomColorCodeError?,
    val canApply: Boolean,
)
