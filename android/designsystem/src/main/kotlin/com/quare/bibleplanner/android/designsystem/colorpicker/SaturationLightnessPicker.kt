package com.quare.bibleplanner.android.designsystem.colorpicker

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private const val PERCENT = 100f
private const val MID_LIGHTNESS = 50
private const val ACCESSIBILITY_STEP = 10
private val squareHeight = 160.dp
private val squareShape = RoundedCornerShape(16.dp)
private val thumbSize = 22.dp
private val thumbOutlineWidth = 1.dp
private val thumbRingWidth = 3.dp

/*
 * Why: the square shows only the colours the ranges allow, saturation growing to the right and lightness to the
 * top, so every point is a colour that can be kept and the thumb never jumps back. Its colours are exact with two
 * gradients: the hue at mid lightness from the least to the most saturated, under white fading out from the top
 * and black fading in to the bottom.
 */
@Composable
fun SaturationLightnessPicker(
    hue: Int,
    saturation: Int,
    lightness: Int,
    saturationRange: IntRange,
    lightnessRange: IntRange,
    labels: SaturationLightnessLabels,
    onColorChange: (saturation: Int, lightness: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val saturationBrush = remember(hue, saturationRange) {
        Brush.horizontalGradient(
            listOf(saturationRange.first, saturationRange.last).map { stop ->
                Color.hsl(
                    hue = hue.toFloat(),
                    saturation = stop / PERCENT,
                    lightness = MID_LIGHTNESS / PERCENT,
                )
            },
        )
    }
    val lightnessBrush = remember(lightnessRange) { createLightnessBrush(lightnessRange) }
    val currentOnColorChange by rememberUpdatedState(onColorChange)
    val currentSaturationRange by rememberUpdatedState(saturationRange)
    val currentSaturation by rememberUpdatedState(saturation)
    val currentLightness by rememberUpdatedState(lightness)
    val currentLightnessRange by rememberUpdatedState(lightnessRange)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(squareHeight)
            .semantics {
                contentDescription = labels.description
                stateDescription = labels.state
                customActions = listOf(
                    labels.moreSaturation to (ACCESSIBILITY_STEP to 0),
                    labels.lessSaturation to (-ACCESSIBILITY_STEP to 0),
                    labels.lighter to (0 to ACCESSIBILITY_STEP),
                    labels.darker to (0 to -ACCESSIBILITY_STEP),
                ).map { (label, step) ->
                    // Why: the latest values, so two quick steps before a recomposition add up.
                    CustomAccessibilityAction(label) {
                        currentOnColorChange(
                            (currentSaturation + step.first).coerceIn(currentSaturationRange),
                            (currentLightness + step.second).coerceIn(currentLightnessRange),
                        )
                        true
                    }
                }
            }
            // Why: the press itself picks the colour, and consuming it keeps the sheet from scrolling under the drag.
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    val pick = { position: Offset ->
                        currentOnColorChange(
                            position.x.toValue(
                                extent = size.width,
                                range = currentSaturationRange,
                            ),
                            (size.height - position.y).toValue(
                                extent = size.height,
                                range = currentLightnessRange,
                            ),
                        )
                    }
                    pick(down.position)
                    drag(down.id) { change ->
                        change.consume()
                        pick(change.position)
                    }
                }
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(squareShape)
                .background(saturationBrush)
                .background(lightnessBrush),
        )
        Box(
            modifier = Modifier
                /*
                 * Why: whole inside the square, so at an edge it sits up to half its size off the touch, and never
                 * mirrored, since the gradient and the touch are not either.
                 */
                .absoluteOffset(
                    x = (maxWidth - thumbSize) * saturation.toFraction(saturationRange),
                    y = (maxHeight - thumbSize) * (1 - lightness.toFraction(lightnessRange)),
                ).size(thumbSize)
                .border(
                    width = thumbOutlineWidth,
                    color = Color.Black,
                    shape = CircleShape,
                ).padding(thumbOutlineWidth)
                .border(
                    width = thumbRingWidth,
                    color = Color.White,
                    shape = CircleShape,
                ),
        )
    }
}

// Why: each half fades to its own colour at no opacity, since fading white straight into black greys the middle.
private fun createLightnessBrush(lightnessRange: IntRange): Brush {
    val middle = (lightnessRange.last - MID_LIGHTNESS).toFloat() / (lightnessRange.last - lightnessRange.first)
    val top = 0f to getLightnessOverlay(lightnessRange.last)
    val bottom = 1f to getLightnessOverlay(lightnessRange.first)
    val stops = if (middle > 0f && middle < 1f) {
        arrayOf(
            top,
            middle to Color.White.copy(alpha = 0f),
            middle to Color.Black.copy(alpha = 0f),
            bottom,
        )
    } else {
        arrayOf(top, bottom)
    }
    return Brush.verticalGradient(colorStops = stops)
}

private fun getLightnessOverlay(lightness: Int): Color {
    val distance = (lightness - MID_LIGHTNESS) / (PERCENT - MID_LIGHTNESS)
    return if (distance >= 0f) Color.White.copy(alpha = distance) else Color.Black.copy(alpha = -distance)
}

private fun Int.toFraction(range: IntRange): Float =
    ((this - range.first).toFloat() / (range.last - range.first)).coerceIn(0f, 1f)

private fun Float.toValue(
    extent: Int,
    range: IntRange,
): Int = (range.first + (this / extent).coerceIn(0f, 1f) * (range.last - range.first)).roundToInt()
