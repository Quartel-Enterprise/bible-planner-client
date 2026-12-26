package com.quare.bibleplanner.windows.bridge.screen.signin

import kotlinx.serialization.Serializable

@Serializable
internal data class LoginNudgeState(
    val isDontShowAgainOn: Boolean,
)
