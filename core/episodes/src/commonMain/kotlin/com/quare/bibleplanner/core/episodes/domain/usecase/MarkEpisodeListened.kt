package com.quare.bibleplanner.core.episodes.domain.usecase

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language

fun interface MarkEpisodeListened {
    suspend operator fun invoke(
        bookId: BookId,
        episode: Int,
        language: Language,
    )
}
