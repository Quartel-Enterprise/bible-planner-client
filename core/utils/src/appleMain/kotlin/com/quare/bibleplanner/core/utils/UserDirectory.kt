package com.quare.bibleplanner.core.utils

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.UnsafeNumber
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathDirectory
import platform.Foundation.NSUserDomainMask

/*
 * Why: the sandbox gives every Apple app these folders of its own, so what goes in them needs no folder of the app's.
 * One function per folder, so that no caller names an NSSearchPathDirectory: it is an NSUInteger, 32 bits on the Apple
 * Watch arm64_32 slice and 64 on the other Apple targets, which a source set shared by both only compiles with the
 * UnsafeNumber opt-in. It stays in this file.
 */
@OptIn(UnsafeNumber::class)
fun resolveUserDocumentsDirectory(): String = resolveUserDirectory(NSDocumentDirectory)

@OptIn(UnsafeNumber::class)
fun resolveUserCachesDirectory(): String = resolveUserDirectory(NSCachesDirectory)

@OptIn(UnsafeNumber::class)
fun resolveUserApplicationSupportDirectory(): String = resolveUserDirectory(NSApplicationSupportDirectory)

@OptIn(ExperimentalForeignApi::class, UnsafeNumber::class)
private fun resolveUserDirectory(directory: NSSearchPathDirectory): String {
    val url = NSFileManager.defaultManager.URLForDirectory(
        directory = directory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )
    return requireNotNull(url?.path)
}
