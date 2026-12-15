package com.quare.bibleplanner.core.episodes.domain.usecase

import com.quare.bibleplanner.core.model.book.BookId

// Why: an episode's share link names its book by the media pipeline's slug, the one FindEpisodeBookId reads back.
fun interface GetEpisodeBookSlug {
    operator fun invoke(bookId: BookId): String
}
