package com.quare.bibleplanner.core.episodes.domain.usecase

import com.quare.bibleplanner.core.model.book.BookId

fun interface MarkEpisodeNotListened {
    suspend operator fun invoke(
        bookId: BookId,
        episode: Int,
    )
}
