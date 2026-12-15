package com.quare.bibleplanner.core.episodes.data.datasource

import com.quare.bibleplanner.core.episodes.data.dto.EpisodeAccessRequestDto
import com.quare.bibleplanner.core.episodes.data.dto.EpisodeAccessResponseDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesDto
import kotlinx.io.Sink

internal interface EpisodesRemoteDataSource {
    suspend fun fetchCatalog(): List<SeriesDto>

    suspend fun fetchSeries(book: String): SeriesDto

    suspend fun fetchAccess(request: EpisodeAccessRequestDto): EpisodeAccessResponseDto

    suspend fun downloadText(url: String): String

    // Why: onBytes gets the bytes written so far and the file's announced size, when the server sends one.
    suspend fun downloadFile(
        url: String,
        destination: Sink,
        onBytes: (Long, Long?) -> Unit,
    )

    /*
     * Why: the file's first offset bytes are already on the device, so only the rest is asked for. openSink gets
     * whether the answer continues them (true) or starts the file over (false); onBytes counts the whole file.
     */
    suspend fun downloadResumableFile(
        url: String,
        offset: Long,
        openSink: (Boolean) -> Sink,
        onBytes: (Long, Long?) -> Unit,
    )
}
