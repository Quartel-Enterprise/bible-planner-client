package com.quare.bibleplanner.core.episodes.domain.repository

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeCatalogResultModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaResultModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesResultModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language

interface EpisodesRepository {
    suspend fun fetchCatalog(): EpisodeCatalogResultModel

    suspend fun fetchSeries(bookId: BookId): EpisodeSeriesResultModel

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
