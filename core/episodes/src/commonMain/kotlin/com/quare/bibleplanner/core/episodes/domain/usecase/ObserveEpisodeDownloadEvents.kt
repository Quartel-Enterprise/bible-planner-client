package com.quare.bibleplanner.core.episodes.domain.usecase

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadEventModel
import kotlinx.coroutines.flow.Flow

fun interface ObserveEpisodeDownloadEvents {
    operator fun invoke(): Flow<EpisodeDownloadEventModel>
}
