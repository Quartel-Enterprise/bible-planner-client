package com.quare.bibleplanner.core.episodes.domain.usecase

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.Flow

fun interface ObserveEpisodeVote {
    operator fun invoke(
        bookId: BookId,
        episode: Int,
    ): Flow<EpisodeVoteModel?>
}
