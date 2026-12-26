package com.quare.bibleplanner.windows.bridge.screen.signin

import kotlinx.serialization.Serializable

// Why: reason is the shared LoginWarningReason's key, which the app picks the message by.
@Serializable
internal data class LoginWarningState(
    val reason: String,
)
