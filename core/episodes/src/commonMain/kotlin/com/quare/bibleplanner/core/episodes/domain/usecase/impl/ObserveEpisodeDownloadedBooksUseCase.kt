package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadedBooksModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeDownloadRepository
import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveEpisodeDownloadedBooks
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class ObserveEpisodeDownloadedBooksUseCase(
    private val repository: EpisodeDownloadRepository,
) : ObserveEpisodeDownloadedBooks {
    override fun invoke(): Flow<EpisodeDownloadedBooksModel> = repository.observeDownloadedBookIds().map { bookIds ->
        EpisodeDownloadedBooksModel(
            isSupported = repository.isSupported,
            bookIds = bookIds,
        )
    }
}
