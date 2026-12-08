package com.quare.bibleplanner.feature.episodes

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaResultModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesResultModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodesRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.CompletableDeferred

internal class FakeEpisodesRepository(
    private val results: Map<BookId, EpisodeSeriesResultModel>,
) : EpisodesRepository {
    val fetchedBookIds = mutableListOf<BookId>()
    var fetchGate: CompletableDeferred<Unit>? = null

    override suspend fun fetchSeries(bookId: BookId): EpisodeSeriesResultModel {
        fetchedBookIds += bookId
        fetchGate?.await()
        return results.getValue(bookId)
    }

    override suspend fun fetchEpisodeMedia(
        bookId: BookId,
        episode: Int,
        language: Language,
    ): EpisodeMediaResultModel = error("unused")
}
