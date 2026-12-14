package com.quare.bibleplanner.core.episodes.domain.model

// Why: progressByKey holds the downloads under way, each from 0 to 1; a finished one leaves it for downloads.
data class EpisodeDownloadsModel(
    val isSupported: Boolean,
    val downloads: List<EpisodeDownloadModel>,
    val progressByKey: Map<EpisodeDownloadKeyModel, Float>,
)
