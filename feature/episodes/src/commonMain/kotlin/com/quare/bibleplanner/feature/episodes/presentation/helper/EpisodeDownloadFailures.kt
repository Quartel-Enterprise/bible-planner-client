package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadEventModel
import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveEpisodeDownloadEvents
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterIsInstance

// Why: the series screen and the player each say a failed download of their own book's episodes.
internal fun ObserveEpisodeDownloadEvents.observeFailures(bookId: BookId): Flow<EpisodeDownloadEventModel.Failed> =
    invoke()
        .filterIsInstance<EpisodeDownloadEventModel.Failed>()
        .filter { event -> event.key.bookId == bookId }
