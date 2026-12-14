package com.quare.bibleplanner.core.chapterlistening.domain.episode

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeProgressRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

internal class FakeEpisodeProgressRepository(
    initial: Map<BookId, List<EpisodeProgressModel>>,
) : EpisodeProgressRepository {
    val progress = MutableStateFlow(initial)
    val saves = mutableListOf<EpisodeProgressSave>()

    override fun observeBookProgress(bookId: BookId): Flow<List<EpisodeProgressModel>> =
        progress.map { byBook -> byBook[bookId].orEmpty() }

    override suspend fun saveProgress(
        bookId: BookId,
        episode: Int,
        language: Language,
        positionSeconds: Double,
        isFinished: Boolean,
    ) {
        saves += EpisodeProgressSave(
            bookId = bookId,
            episode = episode,
            language = language,
            positionSeconds = positionSeconds,
            isFinished = isFinished,
        )
    }

    override suspend fun markListened(
        bookId: BookId,
        episode: Int,
        language: Language,
    ): Unit = error("unused")

    override suspend fun markNotListened(
        bookId: BookId,
        episode: Int,
    ): Unit = error("unused")
}
