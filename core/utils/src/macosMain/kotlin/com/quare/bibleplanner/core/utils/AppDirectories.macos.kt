package com.quare.bibleplanner.core.utils

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSBundle
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL

private const val FALLBACK_DIRECTORY_NAME = "com.quare.bibleplanner.BiblePlanner"

/*
 * Why: the sandbox already gives the app Application Support and Caches of its own, but a build signed without the
 * entitlements shares them with every other app, so its files go in a folder named after its bundle.
 */
fun resolveAppDataDirectory(): String = resolveAppDirectory(resolveUserApplicationSupportDirectory())

fun resolveAppCacheDirectory(): String = resolveAppDirectory(resolveUserCachesDirectory())

@OptIn(ExperimentalForeignApi::class)
private fun resolveAppDirectory(userDirectory: String): String {
    val appDirectory = requireNotNull(
        NSURL
            .fileURLWithPath(
                path = userDirectory,
                isDirectory = true,
            ).URLByAppendingPathComponent(NSBundle.mainBundle.bundleIdentifier ?: FALLBACK_DIRECTORY_NAME),
    )
    NSFileManager.defaultManager.createDirectoryAtURL(
        url = appDirectory,
        withIntermediateDirectories = true,
        attributes = null,
        error = null,
    )
    return requireNotNull(appDirectory.path)
}
