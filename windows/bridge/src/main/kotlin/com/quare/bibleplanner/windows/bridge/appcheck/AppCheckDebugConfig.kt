package com.quare.bibleplanner.windows.bridge.appcheck

import co.touchlab.kermit.Logger
import java.io.File
import java.util.Properties

// Why: what a development build proves itself with. The file is Gradle's, in the build folder, and never ships.
internal data class AppCheckDebugConfig(
    val appId: String,
    val apiKey: String,
    val debugToken: String,
) {
    companion object {
        /*
         * Why: null without the file or one of its values, as in an installed app, which then sends no token. A file that
         * can't be read is as good as none, since the app has more than the episodes to show.
         */
        fun readOrNull(path: String?): AppCheckDebugConfig? {
            val file = path?.let(::File)?.takeIf(File::isFile) ?: return null
            val properties = runCatching { Properties().apply { file.reader().use(::load) } }
                .onFailure { failure ->
                    Logger.withTag("AppCheck").w(failure) { "The debug token's file can't be read" }
                }.getOrNull()
                ?: return null

            fun read(key: String): String? = properties.getProperty(key)?.trim()?.takeIf(String::isNotEmpty)
            return AppCheckDebugConfig(
                appId = read("appId") ?: return null,
                apiKey = read("apiKey") ?: return null,
                debugToken = read("debugToken") ?: return null,
            )
        }
    }
}
