package com.quare.bibleplanner.windows.bridge.devsignin

import com.quare.bibleplanner.windows.bridge.development.readDevelopmentPropertiesOrNull
import com.quare.bibleplanner.windows.bridge.development.readValueOrNull

private const val SECRET_KEY = "secret"
private const val LOG_TAG = "DevSignIn"

// Why: null without the file or its value, as in an installed app, which then offers no test account.
internal fun readDevSignInSecretOrNull(path: String?): String? = readDevelopmentPropertiesOrNull(
    path = path,
    logTag = LOG_TAG,
)?.readValueOrNull(SECRET_KEY)
