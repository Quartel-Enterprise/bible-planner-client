package com.quare.bibleplanner.core.episodes.data.datasource

import com.quare.bibleplanner.core.episodes.data.dto.EpisodeAccessRequestDto
import com.quare.bibleplanner.core.episodes.data.dto.EpisodeAccessResponseDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesDto

internal interface EpisodesRemoteDataSource {
    suspend fun fetchSeries(book: String): SeriesDto

    suspend fun fetchAccess(request: EpisodeAccessRequestDto): EpisodeAccessResponseDto

    suspend fun downloadText(url: String): String
}
