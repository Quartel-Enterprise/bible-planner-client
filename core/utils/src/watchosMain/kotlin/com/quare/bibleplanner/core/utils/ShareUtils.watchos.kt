package com.quare.bibleplanner.core.utils

import co.touchlab.kermit.Logger

// Why: watchOS shares only through a SwiftUI ShareLink, and no watch screen shares anything.
actual fun shareContent(
    message: String,
    imageBytes: ByteArray?,
) {
    Logger.d { "Sharing on the watch: $message" }
}
