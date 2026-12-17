package com.quare.bibleplanner.core.utils

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSBundle
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSDocumentDirectory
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

/*
 * Why: the Mac app has the iOS app's bundle id, so on an Apple silicon Mac it takes over the sandbox container of the
 * iPhone and iPad app, which keeps Room and DataStore in Documents. Keeping them there too opens what that app left.
 * The sandbox makes Documents the container's own, not the user's.
 */
@OptIn(ExperimentalForeignApi::class)
fun resolveSharedWithIosDataDirectory(): String = requireNotNull(
    NSFileManager.defaultManager
        .URLForDirectory(
            directory = NSDocumentDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = true,
            error = null,
        )?.path,
)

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
