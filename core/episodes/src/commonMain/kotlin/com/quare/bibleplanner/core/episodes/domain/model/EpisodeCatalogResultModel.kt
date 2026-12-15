package com.quare.bibleplanner.core.episodes.domain.model

sealed interface EpisodeCatalogResultModel {
    // Why: every series the server published, in canonical Bible order; a book left out has none yet.
    data class Success(
        val series: List<EpisodeSeriesModel>,
    ) : EpisodeCatalogResultModel

    // Why: the series kept with downloads still open while the catalog can't be loaded.
    data class Failed(
        val failure: EpisodeFailureModel,
        val offlineSeries: List<EpisodeSeriesModel>,
    ) : EpisodeCatalogResultModel
}
