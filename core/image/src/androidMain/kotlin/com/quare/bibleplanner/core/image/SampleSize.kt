package com.quare.bibleplanner.core.image

import android.graphics.BitmapFactory

// Why: the avatar crop covers its square, so the photo's shortest side must stay at least the target.
internal fun calculateSampleSize(
    width: Int,
    height: Int,
    targetPx: Int,
): Int = getPowerOfTwoSampleSize(
    measuredSide = minOf(width, height),
    shortestSide = minOf(width, height),
    targetPx = targetPx,
)

// Why: a drawn photo fits inside the cap, so the photo's longest side must stay at least the target.
internal fun calculateFitSampleSize(
    width: Int,
    height: Int,
    targetPx: Int,
): Int = getPowerOfTwoSampleSize(
    measuredSide = maxOf(width, height),
    shortestSide = minOf(width, height),
    targetPx = targetPx,
)

// Why: reads only the header, so a photo's size is known before its pixels are decoded.
internal fun ByteArray.readBitmapBounds(): Pair<Int, Int> {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(this, 0, size, bounds)
    return bounds.outWidth to bounds.outHeight
}

private fun getPowerOfTwoSampleSize(
    measuredSide: Int,
    shortestSide: Int,
    targetPx: Int,
): Int {
    if (shortestSide <= 0 || targetPx <= 0) return 1
    var sampleSize = 1
    while (measuredSide / (sampleSize * 2) >= targetPx) {
        sampleSize *= 2
    }
    return sampleSize
}
