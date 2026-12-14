package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class EpisodeProgressDto(
    @SerialName("user_id") val userId: String,
    @SerialName("book") val book: String,
    @SerialName("episode") val episode: Int,
    @SerialName("language") val language: String,
    @SerialName("position_seconds") val positionSeconds: Double,
    @SerialName("finished") val isFinished: Boolean,
    @SerialName("updated_at") val updatedAt: String,
    @SerialName("finished_at") val finishedAt: String?,
    @SerialName("unfinished_at") val unfinishedAt: String?,
)
