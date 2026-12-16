package com.quare.bibleplanner.feature.episodes.domain.model

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel

sealed interface BookSeriesModel {
    data object Loading : BookSeriesModel

    data class Loaded(
        val seriesProgress: EpisodeSeriesProgressModel,
    ) : BookSeriesModel

    data object NotPublished : BookSeriesModel

    data class Failed(
        val failure: EpisodeFailureModel,
    ) : BookSeriesModel
}
