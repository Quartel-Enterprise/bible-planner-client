package com.quare.bibleplanner.core.episodes.domain.model

// Why: every URL already carries the grant the Worker asks for, so players and image loaders use them as they are.
data class EpisodeMediaModel(
    val timeline: EpisodeTimelineModel,
    val audioUrl: String,
    val subtitlesUrl: String?,
    val thumbnailUrl: String?,
)
