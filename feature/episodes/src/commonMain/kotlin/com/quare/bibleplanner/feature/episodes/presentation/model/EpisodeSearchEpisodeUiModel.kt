package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.model.book.BookId

// Why: an episode a Bible reference points at ("Genesis 3"), shown above the series it belongs to.
data class EpisodeSearchEpisodeUiModel(
    val bookId: BookId,
    val bookName: String,
    val row: EpisodeRowUiModel,
)
