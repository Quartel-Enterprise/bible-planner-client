package com.quare.bibleplanner.windows.bridge.screen.versions

import kotlinx.serialization.Serializable

// Why: progress goes from 0 to 1, and progressText is the percentage as every UI writes it, without its sign.
@Serializable
internal data class DownloadState(
    val status: DownloadStatus,
    val progress: Float,
    val progressText: String,
)
