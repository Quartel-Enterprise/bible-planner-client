package com.quare.bibleplanner.windows.bridge.development

import co.touchlab.kermit.Logger
import java.io.File
import java.util.Properties

/*
 * Why: what only a development build has is in files Gradle writes in the build folder, which never ship. Null without
 * the file, as in an installed app, and a file that can't be read is as good as none: the app has more to show than
 * what the file unlocks.
 */
internal fun readDevelopmentPropertiesOrNull(
    path: String?,
    logTag: String,
): Properties? {
    val file = path?.let(::File)?.takeIf(File::isFile) ?: return null
    return runCatching { Properties().apply { file.reader().use(::load) } }
        .onFailure { failure ->
            Logger.withTag(logTag).w(failure) { "The development file ${file.name} can't be read" }
        }.getOrNull()
}

internal fun Properties.readValueOrNull(key: String): String? = getProperty(key)?.trim()?.takeIf(String::isNotEmpty)
