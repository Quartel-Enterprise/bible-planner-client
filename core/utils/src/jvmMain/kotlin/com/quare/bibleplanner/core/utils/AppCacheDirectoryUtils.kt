package com.quare.bibleplanner.core.utils

import java.io.File

/*
 * Why: files the app can download again belong where the OS and backups treat them as disposable. The variables are a
 * parameter for the tests, as in resolveAppDataDirectory.
 */
fun resolveAppCacheDirectory(getEnvironmentVariable: (String) -> String? = System::getenv): File {
    val userHome = System.getProperty("user.home")
    val cacheDirectory = when (DesktopOs.detect()) {
        DesktopOs.MAC -> File(userHome, "Library/Caches/$DESKTOP_APP_DIRECTORY_NAME")

        DesktopOs.WINDOWS -> File(
            resolveRootDirectory(getEnvironmentVariable("LOCALAPPDATA"), File(userHome, "AppData/Local")),
            "$DESKTOP_APP_DIRECTORY_NAME/Cache",
        )

        DesktopOs.LINUX -> File(
            resolveRootDirectory(getEnvironmentVariable("XDG_CACHE_HOME"), File(userHome, ".cache")),
            DESKTOP_APP_DIRECTORY_NAME,
        )
    }
    // Why: XDG_CACHE_HOME may be relative too, as XDG_DATA_HOME in resolveAppDataDirectory.
    return cacheDirectory.absoluteFile.apply { mkdirs() }
}
