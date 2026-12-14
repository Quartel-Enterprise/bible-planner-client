package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadCoordinator
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeDownloadRepository
import com.quare.bibleplanner.core.episodes.domain.usecase.DeleteAllEpisodeDownloads

// Why: the downloads under way are stopped first, so none writes its files back after they're removed.
internal class DeleteAllEpisodeDownloadsUseCase(
    private val repository: EpisodeDownloadRepository,
    private val coordinator: EpisodeDownloadCoordinator,
) : DeleteAllEpisodeDownloads {
    override suspend fun invoke() {
        coordinator.progress.value.keys
            .forEach { key -> coordinator.cancelAndWait(key) }
        repository.deleteAll()
    }
}
