package com.quare.bibleplanner.core.image

import android.graphics.Bitmap
import java.io.ByteArrayOutputStream

private const val PNG_QUALITY = 100

fun Bitmap.encodeToPng(): ByteArray = ByteArrayOutputStream().use { stream ->
    compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, stream)
    stream.toByteArray()
}
