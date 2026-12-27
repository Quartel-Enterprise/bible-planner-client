package com.quare.bibleplanner.windows.bridge.screen.help

import kotlinx.serialization.Serializable

// Why: the image itself, in base64, or null when it couldn't be read, which leaves the links to the stores.
@Serializable
internal data class MobileAppState(
    val qrCode: String?,
)
