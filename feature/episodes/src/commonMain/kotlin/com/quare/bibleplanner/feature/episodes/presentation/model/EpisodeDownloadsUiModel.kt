package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: every episode downloaded on the device, of any series, so they can be managed from any series.
data class EpisodeDownloadsUiModel(
    val items: List<EpisodeDownloadItemUiModel>,
    val totalBytes: Long,
)
