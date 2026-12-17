package com.quare.bibleplanner.core.episodes.data.datasource

import com.quare.bibleplanner.core.episodes.data.dto.EpisodeVoteDto
import com.quare.bibleplanner.core.episodes.data.model.EpisodeVoteKeyModel

internal interface EpisodeVoteRemoteDataSource {
    suspend fun fetchVoteOrNull(key: EpisodeVoteKeyModel): EpisodeVoteDto?

    suspend fun upsert(dto: EpisodeVoteDto)

    suspend fun delete(key: EpisodeVoteKeyModel)
}
