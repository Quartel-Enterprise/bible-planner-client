package com.quare.bibleplanner.core.image

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.graphics.scale
import java.io.ByteArrayOutputStream

private const val PNG_QUALITY = 100

// Why: the Android screens draw the photos the ViewModels hold as encoded bytes, upright and capped.
fun ByteArray.decodeCappedBitmap(): Bitmap {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(this, 0, size, bounds)
    var sampleSize = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sampleSize * 2) >= MAX_IMAGE_DIMENSION_PX) {
        sampleSize *= 2
    }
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

fun Bitmap.encodeToPng(): ByteArray = ByteArrayOutputStream().use { stream ->
    compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, stream)
    stream.toByteArray()
}
