package com.quare.bibleplanner.core.utils

import java.io.File

/*
 * Why: a test passes its own variables, or it would create the real folder, and once that exists Windows writes the files
 * of an installed app there instead of in the app's own folders.
 */
fun resolveAppDataDirectory(getEnvironmentVariable: (String) -> String? = System::getenv): File {
    val userHome = System.getProperty("user.home")
    val dataDirectory = when (DesktopOs.detect()) {
        DesktopOs.MAC -> File(userHome, "Library/Application Support/$DESKTOP_APP_DIRECTORY_NAME")

        DesktopOs.WINDOWS -> File(
            resolveRootDirectory(getEnvironmentVariable("APPDATA"), File(userHome, "AppData/Roaming")),
            DESKTOP_APP_DIRECTORY_NAME,
        )

        DesktopOs.LINUX -> File(
            resolveRootDirectory(getEnvironmentVariable("XDG_DATA_HOME"), File(userHome, ".local/share")),
            DESKTOP_APP_DIRECTORY_NAME,
        )
    }
    // Why: XDG_DATA_HOME may be relative, and a file URL built from a relative path points somewhere else.
    return dataDirectory.absoluteFile.apply { mkdirs() }
}

internal fun resolveRootDirectory(
    variableValue: String?,
    defaultRoot: File,
): File = variableValue?.takeIf(String::isNotBlank)?.let(::File) ?: defaultRoot
