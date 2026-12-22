package com.quare.bibleplanner.core.utils

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey

/*
 * Why: files that can be downloaded again stay out of iCloud and Time Machine backups. The folder is created here with
 * the flag, so a store that uses it only ever empties it, never deletes it.
 */
@OptIn(ExperimentalForeignApi::class)
fun createDirectoryExcludedFromBackup(path: String) {
    NSFileManager.defaultManager.createDirectoryAtPath(
        path = path,
        withIntermediateDirectories = true,
        attributes = null,
        error = null,
    )
    NSURL.fileURLWithPath(path).setResourceValue(
        value = true,
        forKey = NSURLIsExcludedFromBackupKey,
        error = null,
    )
}
