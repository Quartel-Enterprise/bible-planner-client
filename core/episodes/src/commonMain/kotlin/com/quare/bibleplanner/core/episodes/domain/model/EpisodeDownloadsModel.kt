package com.quare.bibleplanner.core.episodes.domain.model

// Why: progress holds the downloads under way, each from 0 to 1; a finished one leaves it for downloads.
data class EpisodeDownloadsModel(
    val isSupported: Boolean,
    val downloads: List<EpisodeDownloadModel>,
    val progress: Map<EpisodeDownloadKeyModel, Float>,
)
