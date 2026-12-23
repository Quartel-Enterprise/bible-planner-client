package com.quare.bibleplanner.core.episodes.domain.model

data class EpisodeSeriesProgressModel(
    val series: EpisodeSeriesModel,
    val progress: List<EpisodeProgressModel>,
)
