package com.quare.bibleplanner.core.episodes.domain.usecase

import com.quare.bibleplanner.core.model.book.BookId

fun interface MarkSeriesCelebrated {
    suspend operator fun invoke(
        bookId: BookId,
        episodeCount: Int,
    )
}
