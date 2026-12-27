package com.quare.bibleplanner.windows.bridge.appcheck

import java.io.File
import java.util.Properties

// Why: what a development build proves itself with. The file is Gradle's, in the build folder, and never ships.
internal data class AppCheckDebugConfig(
    val appId: String,
    val apiKey: String,
    val debugToken: String,
) {
    companion object {
        // Why: null without the file or one of its values, as in an installed app, which then sends no token.
        fun readOrNull(path: String?): AppCheckDebugConfig? {
            val file = path?.let(::File)?.takeIf(File::isFile) ?: return null
            val properties = Properties().apply { file.reader().use(::load) }

            fun read(key: String): String? = properties.getProperty(key)?.trim()?.takeIf(String::isNotEmpty)
            return AppCheckDebugConfig(
                appId = read("appId") ?: return null,
                apiKey = read("apiKey") ?: return null,
                debugToken = read("debugToken") ?: return null,
            )
        }
    }
}
