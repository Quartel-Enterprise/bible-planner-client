package com.quare.bibleplanner.core.episodes.domain.model

data class EpisodeLanguageDetailsModel(
    val title: String,
    val durationSeconds: Int,
    /*
     * Why: public on the media Worker, and null while its origin isn't known. The episode's drawing is the same in every
     * language; one published without it has a painted thumbnail in each.
     */
    val thumbnailUrl: String?,
)
