package com.quare.bibleplanner.core.image

import kotlin.math.roundToInt

/*
 * Why: a full-resolution camera photo (48 MP and up) is ~190 MB as a bitmap, over the ~100 MB Android refuses to
 * draw, so every picture a screen draws is capped to this longest side. The SwiftUI photo picker caps to it too.
 */
internal const val MAX_IMAGE_DIMENSION_PX = 2048

internal fun getCappedImageSize(
    width: Int,
    height: Int,
): Pair<Int, Int> {
    val longestSide = maxOf(width, height)
    if (longestSide <= MAX_IMAGE_DIMENSION_PX) return width to height
    val scale = MAX_IMAGE_DIMENSION_PX.toFloat() / longestSide
    return (width * scale).roundToInt().coerceAtLeast(1) to (height * scale).roundToInt().coerceAtLeast(1)
}
