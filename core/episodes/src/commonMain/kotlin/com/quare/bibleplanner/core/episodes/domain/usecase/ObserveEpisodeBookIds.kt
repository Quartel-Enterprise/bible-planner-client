package com.quare.bibleplanner.core.episodes.domain.usecase

import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.Flow

// Why: the books whose series is published, in canonical Bible order, so the screens ask the server only for those.
fun interface ObserveEpisodeBookIds {
    operator fun invoke(): Flow<List<BookId>>
}
