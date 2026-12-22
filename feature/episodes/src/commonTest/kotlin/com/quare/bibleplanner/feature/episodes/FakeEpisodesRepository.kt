package com.quare.bibleplanner.feature.episodes

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeCatalogResultModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaResultModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesResultModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodesRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlin.time.Duration

internal class FakeEpisodesRepository(
    private val results: Map<BookId, EpisodeSeriesResultModel>,
) : EpisodesRepository {
    val fetchedBookIds = mutableListOf<BookId>()
    var fetchGate: CompletableDeferred<Unit>? = null
    val mediaResults = mutableMapOf<Language, EpisodeMediaResultModel>()
    val mediaRequests = mutableListOf<Triple<BookId, Int, Language>>()
    val mediaDelays = mutableMapOf<Language, Duration>()

    // Why: null answers the catalog with every successful series of results, as the server lists the published ones.
    var catalogResult: EpisodeCatalogResultModel? = null
    var catalogFetchCount = 0

    // Why: what the server answers when it isn't results, which holds the downloads' series too.
    val publishedResults = mutableMapOf<BookId, EpisodeSeriesResultModel>()
    val savedResults = mutableMapOf<BookId, EpisodeSeriesResultModel>()

    override suspend fun fetchCatalog(): EpisodeCatalogResultModel {
        catalogFetchCount++
        fetchGate?.await()
        return catalogResult ?: EpisodeCatalogResultModel.Success(
            results.entries
                .sortedBy { (bookId, _) -> bookId.ordinal }
                .mapNotNull { (_, result) -> (result as? EpisodeSeriesResultModel.Success)?.series },
        )
    }

    override suspend fun fetchSeries(bookId: BookId): EpisodeSeriesResultModel {
        fetchedBookIds += bookId
        fetchGate?.await()
        return results.getValue(bookId)
    }

    override suspend fun fetchPublishedSeries(bookId: BookId): EpisodeSeriesResultModel {
        val downloadedOrPublished = fetchSeries(bookId)
        return publishedResults[bookId] ?: downloadedOrPublished
    }

    override suspend fun findSavedSeriesOrNull(bookId: BookId): EpisodeSeriesResultModel? = savedResults[bookId]

    override suspend fun fetchEpisodeMedia(
        bookId: BookId,
        episode: Int,
        language: Language,
    ): EpisodeMediaResultModel {
        mediaRequests += Triple(
            first = bookId,
            second = episode,
            third = language,
        )
        mediaDelays[language]?.let { duration -> delay(duration) }
        return mediaResults.getValue(language)
    }

    override suspend fun discardDownloadedMedia(
        bookId: BookId,
        episode: Int,
        language: Language,
    ) = error("unused")
}
