package com.quare.bibleplanner.windows.bridge.appcheck

import com.quare.bibleplanner.core.provider.appcheck.domain.model.AppCheckDebugConfig
import com.quare.bibleplanner.windows.bridge.development.readDevelopmentPropertiesOrNull

private const val LOG_TAG = "AppCheck"

// Why: null without the file or one of its values, as in an installed app, which the Microsoft Store vouches for.
internal fun readAppCheckDebugConfigOrNull(path: String?): AppCheckDebugConfig? {
    val properties = readDevelopmentPropertiesOrNull(
        path = path,
        logTag = LOG_TAG,
    ) ?: return null
    return AppCheckDebugConfig.ofOrNull(
        appId = properties.getProperty("appId"),
        apiKey = properties.getProperty("apiKey"),
        debugToken = properties.getProperty("debugToken"),
    )
}
