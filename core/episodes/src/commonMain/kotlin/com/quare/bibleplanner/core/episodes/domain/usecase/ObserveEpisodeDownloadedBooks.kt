package com.quare.bibleplanner.core.episodes.domain.usecase

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadedBooksModel
import kotlinx.coroutines.flow.Flow

// Why: which books have an episode kept on the device, for a filter, without each download's size or progress.
fun interface ObserveEpisodeDownloadedBooks {
    operator fun invoke(): Flow<EpisodeDownloadedBooksModel>
}
