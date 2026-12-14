package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadCoordinator
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.usecase.StartEpisodeDownload

internal class StartEpisodeDownloadUseCase(
    private val coordinator: EpisodeDownloadCoordinator,
) : StartEpisodeDownload {
    override fun invoke(key: EpisodeDownloadKeyModel) {
        coordinator.start(key)
    }
}
