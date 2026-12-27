package com.quare.bibleplanner.windows.bridge.screen.donation

import kotlinx.serialization.Serializable

// Why: the picture in base64, null when it couldn't be read.
@Serializable
internal data class PixQrState(
    val picture: String?,
)
