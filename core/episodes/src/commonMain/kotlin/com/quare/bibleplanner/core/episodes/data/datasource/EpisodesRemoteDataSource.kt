package com.quare.bibleplanner.core.episodes.data.datasource

import com.quare.bibleplanner.core.episodes.data.dto.EpisodeAccessRequestDto
import com.quare.bibleplanner.core.episodes.data.dto.EpisodeAccessResponseDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesDto
import kotlinx.io.Sink

internal interface EpisodesRemoteDataSource {
    suspend fun fetchSeries(book: String): SeriesDto

    suspend fun fetchAccess(request: EpisodeAccessRequestDto): EpisodeAccessResponseDto

    suspend fun downloadText(url: String): String

    // Why: onBytes gets the bytes written so far and the file's announced size, when the server sends one.
    suspend fun downloadFile(
        url: String,
        destination: Sink,
        onBytes: (Long, Long?) -> Unit,
    )
}
