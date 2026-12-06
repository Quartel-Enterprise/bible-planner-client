package com.quare.bibleplanner.android.designsystem.colorpicker

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush

private const val MIN_HUE = 0f
private const val MAX_HUE = 360f
private val hueBrush = Brush.horizontalGradient(hueColorStops)

@Composable
fun HueBar(
    hue: Int,
    onHueChange: (hue: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    ColorPickerSlider(
        modifier = modifier,
        value = hue.toFloat(),
        valueRange = MIN_HUE..MAX_HUE,
        trackBrush = hueBrush,
        onValueChange = { newHue -> onHueChange(newHue.toInt()) },
    )
}
