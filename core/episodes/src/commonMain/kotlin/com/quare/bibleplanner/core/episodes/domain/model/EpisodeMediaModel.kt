package com.quare.bibleplanner.core.episodes.domain.model

// Why: every URL already carries the grant the Worker asks for, so players and image loaders use them as they are.
data class EpisodeMediaModel(
    val timeline: EpisodeTimelineModel,
    val audioUrl: String,
    val subtitlesUrl: String?,
    val thumbnailUrl: String?,
    // Why: the thumbnail's URL without its grant, which changes on every fetch, so image caches key on it.
    val thumbnailCacheKey: String?,
    // Why: the URLs stop working when their grant expires, so the player asks for them again before this time.
    val expiresAtEpochMillis: Long,
)
