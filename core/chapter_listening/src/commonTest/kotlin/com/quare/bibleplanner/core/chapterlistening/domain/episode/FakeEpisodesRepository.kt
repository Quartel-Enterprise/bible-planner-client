package com.quare.bibleplanner.core.chapterlistening.domain.episode

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeCatalogResultModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaResultModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesResultModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodesRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.CompletableDeferred

internal class FakeEpisodesRepository(
    var result: EpisodeMediaResultModel,
) : EpisodesRepository {
    val requests = mutableListOf<EpisodeMediaRequest>()
    var gate: CompletableDeferred<Unit>? = null
    val discardedDownloads = mutableListOf<EpisodeMediaRequest>()

    override suspend fun fetchCatalog(): EpisodeCatalogResultModel = error("unused")

    override suspend fun fetchSeries(bookId: BookId): EpisodeSeriesResultModel = error("unused")

    override suspend fun fetchPublishedSeries(bookId: BookId): EpisodeSeriesResultModel = error("unused")

    override suspend fun findSavedSeriesOrNull(bookId: BookId): EpisodeSeriesResultModel? = error("unused")

    override suspend fun fetchEpisodeMedia(
        bookId: BookId,
        episode: Int,
        language: Language,
    ): EpisodeMediaResultModel {
        requests += EpisodeMediaRequest(
            bookId = bookId,
            episode = episode,
            language = language,
        )
        gate?.await()
        return result
    }

    override suspend fun discardDownloadedMedia(
        bookId: BookId,
        episode: Int,
        language: Language,
    ) {
        discardedDownloads += EpisodeMediaRequest(
            bookId = bookId,
            episode = episode,
            language = language,
        )
    }
}
