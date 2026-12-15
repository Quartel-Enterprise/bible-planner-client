package com.quare.bibleplanner.core.image

import android.graphics.Bitmap
import androidx.core.graphics.scale

// Why: the Android screens draw the photos the ViewModels hold as encoded bytes, upright and capped.
fun ByteArray.decodeCappedBitmap(): Bitmap {
    val (boundsWidth, boundsHeight) = readBitmapBounds()
    val sampleSize = calculateFitSampleSize(
        width = boundsWidth,
        height = boundsHeight,
        targetPx = MAX_IMAGE_DIMENSION_PX,
    )
    val decoded = decodeUprightBitmap(sampleSize) ?: throw UnsupportedImageFormatException()
    val (width, height) = getCappedImageSize(
        width = decoded.width,
        height = decoded.height,
    )
    if (width == decoded.width && height == decoded.height) return decoded
    val capped = decoded.scale(
        width = width,
        height = height,
    )
    decoded.recycle()
    return capped
}
