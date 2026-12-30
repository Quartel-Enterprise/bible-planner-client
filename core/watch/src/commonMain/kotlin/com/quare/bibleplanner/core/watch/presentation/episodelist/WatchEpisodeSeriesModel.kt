package com.quare.bibleplanner.core.watch.presentation.episodelist

import com.quare.bibleplanner.core.model.book.BookId

data class WatchEpisodeSeriesModel(
    val bookId: BookId,
    val coverUrl: String?,
    val completedCount: Int,
    val episodeCount: Int,
    val rows: List<WatchEpisodeRowModel>,
)
