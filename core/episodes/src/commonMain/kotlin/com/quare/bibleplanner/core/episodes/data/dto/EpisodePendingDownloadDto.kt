package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Why: a download under way; basePath is null until the episode's grant names its versioned folder.
@Serializable
internal data class EpisodePendingDownloadDto(
    @SerialName("book") val book: String,
    @SerialName("episode") val episode: Int,
    @SerialName("language") val language: String,
    @SerialName("base_path") val basePath: String?,
    @SerialName("started_at") val startedAtEpochMillis: Long,
)
