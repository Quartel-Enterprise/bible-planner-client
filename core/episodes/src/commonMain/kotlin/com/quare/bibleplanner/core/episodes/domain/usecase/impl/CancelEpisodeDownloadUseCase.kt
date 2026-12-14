package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadCoordinator
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.usecase.CancelEpisodeDownload

internal class CancelEpisodeDownloadUseCase(
    private val coordinator: EpisodeDownloadCoordinator,
) : CancelEpisodeDownload {
    override fun invoke(key: EpisodeDownloadKeyModel) {
        coordinator.cancel(key)
    }
}
