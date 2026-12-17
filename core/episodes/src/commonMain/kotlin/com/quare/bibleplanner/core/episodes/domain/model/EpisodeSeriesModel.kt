package com.quare.bibleplanner.core.episodes.domain.model

import com.quare.bibleplanner.core.model.book.BookId

data class EpisodeSeriesModel(
    val bookId: BookId,
    val episodeCount: Int,
    val parts: List<EpisodeSeriesPartModel>,
    val episodes: List<EpisodeModel>,
    // Why: the series' own picture with no text, public on the media Worker; null for a series published without one.
    val coverUrl: String?,
)
