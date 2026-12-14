package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadCoordinator
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.usecase.RunInterruptedEpisodeDownload

internal class RunInterruptedEpisodeDownloadUseCase(
    private val coordinator: EpisodeDownloadCoordinator,
) : RunInterruptedEpisodeDownload {
    override suspend fun invoke(key: EpisodeDownloadKeyModel) {
        coordinator.runInterrupted(key)
    }
}
