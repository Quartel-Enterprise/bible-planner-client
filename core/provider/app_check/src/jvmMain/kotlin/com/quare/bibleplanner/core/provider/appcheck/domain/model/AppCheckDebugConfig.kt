package com.quare.bibleplanner.core.provider.appcheck.domain.model

import co.touchlab.kermit.Logger
import java.io.File
import java.util.Properties

// Why: what a development build proves itself with where Firebase has no App Check SDK. It never ships.
data class AppCheckDebugConfig(
    val appId: String,
    val apiKey: String,
    val debugToken: String,
) {
    // Why: the API key and the debug token are secrets, so a config that reaches a log or an error shows neither.
    override fun toString(): String = "AppCheckDebugConfig(appId=$appId)"

    companion object {
        /*
         * Why: null without the file or one of its values, as in an installed app. A file that can't be read is as good
         * as none, since the app has more than the episodes to show.
         */
        fun readOrNull(path: String?): AppCheckDebugConfig? {
            val file = path?.let(::File)?.takeIf(File::isFile) ?: return null
            val properties = runCatching { Properties().apply { file.reader().use(::load) } }
                .onFailure { failure ->
                    Logger.withTag("AppCheck").w(failure) { "The debug token's file can't be read" }
                }.getOrNull()
                ?: return null
            return ofOrNull(
                appId = properties.getProperty("appId"),
                apiKey = properties.getProperty("apiKey"),
                debugToken = properties.getProperty("debugToken"),
            )
        }

        // Why: null when one value is missing or blank, since Firebase refuses an exchange without all three.
        fun ofOrNull(
            appId: String?,
            apiKey: String?,
            debugToken: String?,
        ): AppCheckDebugConfig? = AppCheckDebugConfig(
            appId = appId.trimmedOrNull() ?: return null,
            apiKey = apiKey.trimmedOrNull() ?: return null,
            debugToken = debugToken.trimmedOrNull() ?: return null,
        )

        private fun String?.trimmedOrNull(): String? = this?.trim()?.takeIf(String::isNotEmpty)
    }
}
