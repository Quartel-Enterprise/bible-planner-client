package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadCoordinator
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadsModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeDownloadRepository
import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveEpisodeDownloads
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

internal class ObserveEpisodeDownloadsUseCase(
    private val repository: EpisodeDownloadRepository,
    private val coordinator: EpisodeDownloadCoordinator,
) : ObserveEpisodeDownloads {
    override fun invoke(): Flow<EpisodeDownloadsModel> = combine(
        repository.observeDownloads(),
        coordinator.progressByKey,
    ) { downloads, progress ->
        EpisodeDownloadsModel(
            isSupported = coordinator.isSupported,
            downloads = downloads,
            progressByKey = progress,
        )
    }
}
