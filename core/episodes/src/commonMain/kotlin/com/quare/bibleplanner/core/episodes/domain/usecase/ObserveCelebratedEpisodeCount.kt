package com.quare.bibleplanner.core.episodes.domain.usecase

import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.Flow

fun interface ObserveCelebratedEpisodeCount {
    operator fun invoke(bookId: BookId): Flow<Int?>
}
