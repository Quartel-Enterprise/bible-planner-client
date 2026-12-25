package com.quare.bibleplanner.core.utils

import java.io.File

fun resolveAppDataDirectory(): File {
    val userHome = System.getProperty("user.home")
    val dataDirectory = when (DesktopOs.detect()) {
        DesktopOs.MAC -> File(userHome, "Library/Application Support/$DESKTOP_APP_DIRECTORY_NAME")
        DesktopOs.WINDOWS -> File(getWindowsAppDataRoot(userHome), DESKTOP_APP_DIRECTORY_NAME)
        DesktopOs.LINUX -> File(getLinuxDataRoot(userHome), DESKTOP_APP_DIRECTORY_NAME)
    }
    // Why: XDG_DATA_HOME may be relative, and a file URL built from a relative path points somewhere else.
    return dataDirectory.absoluteFile.apply { mkdirs() }
}

private fun getWindowsAppDataRoot(userHome: String): String = System.getenv("APPDATA")?.takeIf(String::isNotBlank)
    ?: File(userHome, "AppData/Roaming").absolutePath

private fun getLinuxDataRoot(userHome: String): String = System.getenv("XDG_DATA_HOME")?.takeIf(String::isNotBlank)
    ?: File(userHome, ".local/share").absolutePath
