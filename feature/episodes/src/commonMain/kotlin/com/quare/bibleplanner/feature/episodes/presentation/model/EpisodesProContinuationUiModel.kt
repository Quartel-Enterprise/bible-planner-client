package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.model.book.BookId

// Why: where the series heard last goes on for someone without Pro, listed under the episode they can play.
data class EpisodesProContinuationUiModel(
    val bookId: BookId,
    val bookName: String,
    val episodeNumber: Int,
    val title: String,
)
