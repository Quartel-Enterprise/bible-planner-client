package com.quare.bibleplanner.core.episodes.domain.model

sealed interface EpisodeMediaResultModel {
    data class Success(
        val media: EpisodeMediaModel,
    ) : EpisodeMediaResultModel

    data class Failed(
        val failure: EpisodeFailureModel,
    ) : EpisodeMediaResultModel
}
