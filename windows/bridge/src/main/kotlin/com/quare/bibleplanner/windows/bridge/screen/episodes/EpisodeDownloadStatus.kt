package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.Serializable

// Why: Unavailable where the app keeps no downloads.
@Serializable
internal enum class EpisodeDownloadStatus {
    Unavailable,
    None,
    Downloading,
    Downloaded,
}
