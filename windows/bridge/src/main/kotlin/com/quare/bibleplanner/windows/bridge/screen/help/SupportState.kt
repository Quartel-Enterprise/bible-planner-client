package com.quare.bibleplanner.windows.bridge.screen.help

import kotlinx.serialization.Serializable

// Why: what goes in the message. accountEmail is null logged out, and locale and isPro while they load.
@Serializable
internal data class SupportState(
    val email: String,
    val appVersion: String,
    val locale: String?,
    val accountEmail: String?,
    val isPro: Boolean?,
    val hasWhatsApp: Boolean,
)
