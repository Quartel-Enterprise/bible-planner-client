package com.quare.bibleplanner.feature.episodes.domain.model

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.model.book.BookId

sealed interface EpisodeCatalogModel {
    data object Loading : EpisodeCatalogModel

    /*
     * Why: in canonical Bible order, the books whose series the server published, and the books still waiting for
     * one, shown as coming soon. hasFailedSeries tells that the catalog couldn't be loaded and only the series kept
     * with downloads are listed, so the tab offers to try again.
     */
    data class Loaded(
        val series: List<EpisodeSeriesProgressModel>,
        val comingSoonBookIds: List<BookId>,
        val hasFailedSeries: Boolean,
    ) : EpisodeCatalogModel

    data class Failed(
        val failure: EpisodeFailureModel,
    ) : EpisodeCatalogModel
}
