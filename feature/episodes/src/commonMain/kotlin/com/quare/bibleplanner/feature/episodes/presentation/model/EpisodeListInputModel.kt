package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadedBooksModel

// Why: what the person asked of the catalog's list: the search text, the menus' sort and filters, and the downloads.
internal data class EpisodeListInputModel(
    val query: String,
    val options: EpisodeListOptionsModel,
    val downloaded: EpisodeDownloadedBooksModel,
)
