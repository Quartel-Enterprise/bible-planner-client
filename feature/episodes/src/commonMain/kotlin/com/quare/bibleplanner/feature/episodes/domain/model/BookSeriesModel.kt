package com.quare.bibleplanner.feature.episodes.domain.model

sealed interface BookSeriesModel {
    data object Loading : BookSeriesModel

    data class Loaded(
        val seriesProgress: EpisodeSeriesProgressModel,
    ) : BookSeriesModel

    data object NotPublished : BookSeriesModel

    data object Failed : BookSeriesModel
}
