package com.quare.bibleplanner.core.episodes.domain.model

// Why: every URL already carries the grant the Worker asks for, so players and image loaders use them as they are.
data class EpisodeMediaModel(
    val timeline: EpisodeTimelineModel,
    val audioUrl: String,
    // Why: set when the episode was downloaded, so the player reads the file instead of streaming its URL.
    val audioFilePath: String?,
    val subtitlesUrl: String?,
    val thumbnail: EpisodeImageModel?,
    // Why: the URLs stop working when their grant expires, so the player asks for them again before this time.
    val expiresAtEpochMillis: Long,
)
