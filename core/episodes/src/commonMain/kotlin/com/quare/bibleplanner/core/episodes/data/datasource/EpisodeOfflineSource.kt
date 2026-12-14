package com.quare.bibleplanner.core.episodes.data.datasource

import com.quare.bibleplanner.core.episodes.data.dto.SeriesDto
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language

// Why: a downloaded episode plays from the device, and its series lists it with no connection.
internal interface EpisodeOfflineSource {
    suspend fun findMediaOrNull(
        bookId: BookId,
        episode: Int,
        language: Language,
    ): EpisodeMediaModel?

    suspend fun findSeriesOrNull(bookSlug: String): SeriesDto?
}
