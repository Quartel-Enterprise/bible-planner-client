package com.quare.bibleplanner.core.utils

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.UnsafeNumber
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.create
import platform.posix.memcpy

/*
 * Why: every Apple bridge that hands encoded bytes to UIKit, AppKit or Swift (a picked photo, a rendered share card,
 * a font) copies them through this one pair, so the empty array case (addressOf(0) throws on it) is handled once.
 * NSUInteger is 32 bits on the Apple Watch arm64_32 slice and 64 on the other Apple targets, hence convert() and the
 * UnsafeNumber opt-in, without which this source set compiles for each target but not as the one they share.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class, UnsafeNumber::class)
fun ByteArray.toNSData(): NSData = if (isEmpty()) {
    NSData()
} else {
    usePinned { pinned ->
        NSData.create(
            bytes = pinned.addressOf(0),
            length = size.convert(),
        )
    }
}

@OptIn(ExperimentalForeignApi::class, UnsafeNumber::class)
fun NSData.toByteArray(): ByteArray {
    val size = length.toInt()
    val bytes = ByteArray(size)
    if (size > 0) {
        bytes.usePinned { pinned ->
            memcpy(pinned.addressOf(0), this.bytes, length)
        }
    }
    return bytes
}
