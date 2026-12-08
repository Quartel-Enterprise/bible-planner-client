package com.quare.bibleplanner.feature.episodes.domain.model

sealed interface EpisodeCatalogModel {
    data object Loading : EpisodeCatalogModel

    // Why: in canonical Bible order, only the books whose series the server published.
    data class Loaded(
        val series: List<EpisodeSeriesProgressModel>,
    ) : EpisodeCatalogModel

    data object Failed : EpisodeCatalogModel
}
