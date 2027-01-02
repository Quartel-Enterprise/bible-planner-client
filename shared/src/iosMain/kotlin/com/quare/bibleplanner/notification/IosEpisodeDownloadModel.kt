package com.quare.bibleplanner.notification

// Why: title is in the episode's own language, and null when no catalog ever reached the device.
data class IosEpisodeDownloadModel(
    val downloadId: String,
    val bookId: String,
    val episodeNumber: Int,
    val title: String?,
)
