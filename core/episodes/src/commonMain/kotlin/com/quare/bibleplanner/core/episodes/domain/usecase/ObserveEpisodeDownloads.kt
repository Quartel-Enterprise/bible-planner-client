package com.quare.bibleplanner.core.episodes.domain.usecase

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadsModel
import kotlinx.coroutines.flow.Flow

fun interface ObserveEpisodeDownloads {
    operator fun invoke(): Flow<EpisodeDownloadsModel>
}
