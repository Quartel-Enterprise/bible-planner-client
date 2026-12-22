package com.quare.bibleplanner.core.episodes.domain.repository

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeCatalogResultModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaResultModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesResultModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language

interface EpisodesRepository {
    suspend fun fetchCatalog(): EpisodeCatalogResultModel

    // Why: a failed call falls back to the series the book's downloads were made with, however old.
    suspend fun fetchSeries(bookId: BookId): EpisodeSeriesResultModel

    // Why: only what the server says now, for who already has a series to show when it can't be asked.
    suspend fun fetchPublishedSeries(bookId: BookId): EpisodeSeriesResultModel

    /*
     * Why: what the device last knew of the book's series, however old, so a screen has something to draw while
     * fetchSeries asks for the current one; null when no catalog ever reached it. Never Failed.
     */
    suspend fun findSavedSeriesOrNull(bookId: BookId): EpisodeSeriesResultModel?

    suspend fun fetchEpisodeMedia(
        bookId: BookId,
        episode: Int,
        language: Language,
    ): EpisodeMediaResultModel

    // Why: a downloaded file the player can't read is dropped, so the next fetch streams the episode.
    suspend fun discardDownloadedMedia(
        bookId: BookId,
        episode: Int,
        language: Language,
    )
}
