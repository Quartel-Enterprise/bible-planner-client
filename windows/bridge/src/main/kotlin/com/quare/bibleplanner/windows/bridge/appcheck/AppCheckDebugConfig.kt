package com.quare.bibleplanner.windows.bridge.appcheck

import com.quare.bibleplanner.windows.bridge.development.readDevelopmentPropertiesOrNull
import com.quare.bibleplanner.windows.bridge.development.readValueOrNull

// Why: what a development build proves itself with. The file is Gradle's, in the build folder, and never ships.
internal data class AppCheckDebugConfig(
    val appId: String,
    val apiKey: String,
    val debugToken: String,
) {
    companion object {
        private const val LOG_TAG = "AppCheck"

        // Why: null without the file or one of its values, as in an installed app.
        fun readOrNull(path: String?): AppCheckDebugConfig? {
            val properties = readDevelopmentPropertiesOrNull(
                path = path,
                logTag = LOG_TAG,
            ) ?: return null
            return AppCheckDebugConfig(
                appId = properties.readValueOrNull("appId") ?: return null,
                apiKey = properties.readValueOrNull("apiKey") ?: return null,
                debugToken = properties.readValueOrNull("debugToken") ?: return null,
            )
        }
    }
}
