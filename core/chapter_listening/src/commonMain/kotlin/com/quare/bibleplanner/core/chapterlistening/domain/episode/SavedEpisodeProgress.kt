package com.quare.bibleplanner.core.chapterlistening.domain.episode

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language

internal data class SavedEpisodeProgress(
    val bookId: BookId,
    val episode: Int,
    val language: Language,
    val positionSeconds: Double,
    val isFinished: Boolean,
)
