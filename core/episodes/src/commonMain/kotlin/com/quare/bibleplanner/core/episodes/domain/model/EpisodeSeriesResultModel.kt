package com.quare.bibleplanner.core.episodes.domain.model

sealed interface EpisodeSeriesResultModel {
    data class Success(
        val series: EpisodeSeriesModel,
    ) : EpisodeSeriesResultModel

    data object NotPublished : EpisodeSeriesResultModel

    data class Failed(
        val failure: EpisodeFailureModel,
    ) : EpisodeSeriesResultModel
}
