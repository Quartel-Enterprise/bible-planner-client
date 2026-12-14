package com.quare.bibleplanner.core.episodes.data.datasource

import com.quare.bibleplanner.core.episodes.data.dto.SeriesDto
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language

// Why: a downloaded episode plays from the device, and its series lists it with no connection.
internal interface EpisodeOfflineSource {
    /*
     * Why: null when not downloaded, or when the server publishes another version; that version is only asked for
     * when there is a download, and is null when it can't be known (offline).
     */
    suspend fun findMediaOrNull(
        bookId: BookId,
        episode: Int,
        language: Language,
        fetchPublishedVersion: suspend () -> Int?,
    ): EpisodeMediaModel?

    suspend fun discardMedia(
        bookId: BookId,
        episode: Int,
        language: Language,
    )

    suspend fun findSeriesOrNull(bookSlug: String): SeriesDto?
}
