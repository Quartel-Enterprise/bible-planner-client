package com.quare.bibleplanner.core.utils

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathDirectory
import platform.Foundation.NSUserDomainMask

// Why: the sandbox gives every Apple app these folders of its own, so what goes in them needs no folder of the app's.
@OptIn(ExperimentalForeignApi::class)
fun resolveUserDirectory(directory: NSSearchPathDirectory): String {
    val url = NSFileManager.defaultManager.URLForDirectory(
        directory = directory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )
    return requireNotNull(url?.path)
}
