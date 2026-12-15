package com.quare.bibleplanner.core.image

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.CoreFoundation.CFDataCreate
import platform.CoreFoundation.CFDictionaryGetValue
import platform.CoreFoundation.CFDictionaryRef
import platform.CoreFoundation.CFNumberGetValue
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringRef
import platform.CoreFoundation.kCFNumberIntType
import platform.ImageIO.CGImageSourceCopyPropertiesAtIndex
import platform.ImageIO.CGImageSourceCreateWithData
import platform.ImageIO.CGImageSourceGetCount
import platform.ImageIO.kCGImagePropertyOrientation
import platform.ImageIO.kCGImagePropertyPixelHeight
import platform.ImageIO.kCGImagePropertyPixelWidth

// Why: EXIF orientations 5 to 8 turn the picture a quarter, so it draws with its width and height swapped.
private val quarterTurnOrientations = 5..8

// Why: ImageIO reads the size and the EXIF orientation from the header, without decoding the pixels.
@OptIn(ExperimentalForeignApi::class)
internal actual fun ByteArray.readUprightImageSize(): Pair<Int, Int>? {
    if (isEmpty()) return null
    val data = usePinned { pinned ->
        CFDataCreate(
            allocator = null,
            bytes = pinned.addressOf(0).reinterpret(),
            length = size.convert(),
        )
    } ?: return null
    try {
        val source = CGImageSourceCreateWithData(
            data = data,
            options = null,
        ) ?: return null
        try {
            if (CGImageSourceGetCount(source) == 0uL) return null
            val properties = CGImageSourceCopyPropertiesAtIndex(
                isrc = source,
                index = 0u,
                options = null,
            ) ?: return null
            try {
                return properties.readUprightSize()
            } finally {
                CFRelease(properties)
            }
        } finally {
            CFRelease(source)
        }
    } finally {
        CFRelease(data)
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun CFDictionaryRef.readUprightSize(): Pair<Int, Int>? {
    val width = readInt(kCGImagePropertyPixelWidth)?.takeIf { it > 0 } ?: return null
    val height = readInt(kCGImagePropertyPixelHeight)?.takeIf { it > 0 } ?: return null
    return if (readInt(kCGImagePropertyOrientation) in quarterTurnOrientations) height to width else width to height
}

@OptIn(ExperimentalForeignApi::class)
private fun CFDictionaryRef.readInt(key: CFStringRef?): Int? {
    val number = CFDictionaryGetValue(
        theDict = this,
        key = key,
    ) ?: return null
    return memScoped {
        val result = alloc<IntVar>()
        val read = CFNumberGetValue(
            number = number.reinterpret(),
            theType = kCFNumberIntType,
            valuePtr = result.ptr,
        )
        if (read) result.value else null
    }
}
