package com.quare.bibleplanner.core.episodes.domain.model

data class EpisodeLanguageDetailsModel(
    val title: String,
    val durationSeconds: Int,
    // Why: the episode's cover in this language, public on the media Worker; null while its origin isn't known.
    val thumbnailUrl: String?,
)
