package com.quare.bibleplanner.feature.episodes.domain.model

sealed interface EpisodeCatalogModel {
    data object Loading : EpisodeCatalogModel

    /*
     * Why: in canonical Bible order, only the books whose series the server published. hasFailedSeries tells that at
     * least one more series couldn't be loaded, so the tab offers to try it again.
     */
    data class Loaded(
        val series: List<EpisodeSeriesProgressModel>,
        val hasFailedSeries: Boolean,
    ) : EpisodeCatalogModel

    data object Failed : EpisodeCatalogModel
}
