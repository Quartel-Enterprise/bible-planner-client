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
            getWindowsLocalAppDataRoot(userHome, getEnvironmentVariable),
            "$DESKTOP_APP_DIRECTORY_NAME/Cache",
        )

        DesktopOs.LINUX -> File(getLinuxCacheRoot(userHome, getEnvironmentVariable), DESKTOP_APP_DIRECTORY_NAME)
    }
    cacheDirectory.mkdirs()
    return cacheDirectory
}

private fun getWindowsLocalAppDataRoot(
    userHome: String,
    getEnvironmentVariable: (String) -> String?,
): String = getEnvironmentVariable("LOCALAPPDATA")?.takeIf(String::isNotBlank)
    ?: File(userHome, "AppData/Local").absolutePath

private fun getLinuxCacheRoot(
    userHome: String,
    getEnvironmentVariable: (String) -> String?,
): String = getEnvironmentVariable("XDG_CACHE_HOME")?.takeIf(String::isNotBlank)
    ?: File(userHome, ".cache").absolutePath
