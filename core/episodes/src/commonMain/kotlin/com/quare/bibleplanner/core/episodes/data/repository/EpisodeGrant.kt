package com.quare.bibleplanner.core.episodes.data.repository

internal data class EpisodeGrant(
    val baseUrl: String,
    val grant: String,
    val expiresAtEpochMillis: Long,
)
