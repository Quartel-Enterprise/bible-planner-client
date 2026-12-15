package com.quare.bibleplanner.core.image

internal actual fun ByteArray.readUprightImageSize(): Pair<Int, Int>? {
    val (width, height) = readBitmapBounds()
    if (width <= 0 || height <= 0) return null
    return if (isExifQuarterTurned()) height to width else width to height
}
