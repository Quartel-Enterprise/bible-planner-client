package com.quare.bibleplanner.core.episodes.domain.model

sealed interface EpisodeDownloadResultModel {
    data class Success(
        val download: EpisodeDownloadModel,
    ) : EpisodeDownloadResultModel

    data class Failed(
        val failure: EpisodeFailureModel,
    ) : EpisodeDownloadResultModel

    // Why: a full disk is the person's to free, not a missing connection or a server error to try again.
    data object NoStorage : EpisodeDownloadResultModel
}
