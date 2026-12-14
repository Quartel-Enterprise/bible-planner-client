package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadCoordinator
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeDownloadRepository
import com.quare.bibleplanner.core.episodes.domain.usecase.DeleteEpisodeDownload

// Why: a download still under way is stopped first, so it can't write its files back after they're removed.
internal class DeleteEpisodeDownloadUseCase(
    private val repository: EpisodeDownloadRepository,
    private val coordinator: EpisodeDownloadCoordinator,
) : DeleteEpisodeDownload {
    override suspend fun invoke(key: EpisodeDownloadKeyModel) {
        coordinator.cancelAndWait(key)
        repository.delete(key)
    }
}
