package com.quare.bibleplanner.core.utils

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSBundle
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathDirectory
import platform.Foundation.NSUserDomainMask

private const val FALLBACK_DIRECTORY_NAME = "com.quare.bibleplanner.BiblePlanner"

/*
 * Why: the sandbox already gives the app Application Support and Caches of its own, but a build signed without the
 * entitlements shares them with every other app, so its files go in a folder named after its bundle.
 */
fun resolveAppDataDirectory(): String = resolveAppDirectory(NSApplicationSupportDirectory)

fun resolveAppCacheDirectory(): String = resolveAppDirectory(NSCachesDirectory)

@OptIn(ExperimentalForeignApi::class)
private fun resolveAppDirectory(directory: NSSearchPathDirectory): String {
    val fileManager = NSFileManager.defaultManager
    val root = fileManager.URLForDirectory(
        directory = directory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )
    val appDirectory = requireNotNull(
        root?.URLByAppendingPathComponent(NSBundle.mainBundle.bundleIdentifier ?: FALLBACK_DIRECTORY_NAME),
    )
    fileManager.createDirectoryAtURL(
        url = appDirectory,
        withIntermediateDirectories = true,
        attributes = null,
        error = null,
    )
    return requireNotNull(appDirectory.path)
}
