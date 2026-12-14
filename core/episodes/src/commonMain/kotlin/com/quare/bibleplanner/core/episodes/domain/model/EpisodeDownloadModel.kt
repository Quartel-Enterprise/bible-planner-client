package com.quare.bibleplanner.core.episodes.domain.model

data class EpisodeDownloadModel(
    val key: EpisodeDownloadKeyModel,
    val version: Int,
    val sizeBytes: Long,
    val downloadedAtEpochMillis: Long,
)
