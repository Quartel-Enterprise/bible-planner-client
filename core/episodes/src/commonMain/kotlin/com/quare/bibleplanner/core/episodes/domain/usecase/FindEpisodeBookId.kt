package com.quare.bibleplanner.core.episodes.domain.usecase

import com.quare.bibleplanner.core.model.book.BookId

// Why: an episode's share link names its book by the media pipeline's slug ("genesis", "1-samuel"), as the server does.
fun interface FindEpisodeBookId {
    operator fun invoke(slug: String): BookId?
}
