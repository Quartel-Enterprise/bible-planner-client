package com.quare.bibleplanner.core.episodes.domain.model

import com.quare.bibleplanner.core.model.book.BookId

data class EpisodeSeriesModel(
    val bookId: BookId,
    val episodeCount: Int,
    val parts: List<EpisodeSeriesPartModel>,
    val episodes: List<EpisodeModel>,
)
