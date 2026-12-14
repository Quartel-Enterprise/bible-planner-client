package com.quare.bibleplanner.feature.episodes

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeProgressRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeEpisodeProgressRepository : EpisodeProgressRepository {
    private val progressByBook = mutableMapOf<BookId, MutableStateFlow<List<EpisodeProgressModel>>>()

    fun progressOf(bookId: BookId): MutableStateFlow<List<EpisodeProgressModel>> =
        progressByBook.getOrPut(bookId) { MutableStateFlow(emptyList()) }

    override fun observeBookProgress(bookId: BookId): Flow<List<EpisodeProgressModel>> = progressOf(bookId)

    override suspend fun saveProgress(
        bookId: BookId,
        episode: Int,
        language: Language,
        positionSeconds: Double,
        isFinished: Boolean,
    ): Unit = error("unused")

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
