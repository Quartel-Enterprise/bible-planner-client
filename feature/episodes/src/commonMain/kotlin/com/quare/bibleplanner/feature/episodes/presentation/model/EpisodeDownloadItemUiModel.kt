package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language

data class EpisodeDownloadItemUiModel(
    val bookId: BookId,
    val bookName: String,
    val episodeNumber: Int,
    val language: Language,
    val sizeBytes: Long,
)
