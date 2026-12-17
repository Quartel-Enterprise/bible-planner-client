package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Why: updated_at is left out, so the server stamps it.
@Serializable
internal data class EpisodeVoteDto(
    @SerialName("user_id") val userId: String,
    @SerialName("book") val book: String,
    @SerialName("episode") val episode: Int,
    @SerialName("vote") val vote: String,
    @SerialName("language") val language: String,
)
