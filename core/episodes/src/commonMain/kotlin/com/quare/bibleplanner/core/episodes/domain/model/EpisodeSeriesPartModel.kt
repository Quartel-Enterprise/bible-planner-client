package com.quare.bibleplanner.core.episodes.domain.model

data class EpisodeSeriesPartModel(
    val id: String,
    val title: String,
    val firstEpisode: Int,
    val lastEpisode: Int,
)
