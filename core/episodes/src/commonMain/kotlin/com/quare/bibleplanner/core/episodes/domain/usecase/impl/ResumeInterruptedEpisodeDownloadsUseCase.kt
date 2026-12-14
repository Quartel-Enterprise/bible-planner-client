package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadCoordinator
import com.quare.bibleplanner.core.episodes.domain.usecase.ResumeInterruptedEpisodeDownloads

internal class ResumeInterruptedEpisodeDownloadsUseCase(
    private val coordinator: EpisodeDownloadCoordinator,
) : ResumeInterruptedEpisodeDownloads {
    override fun invoke() {
        coordinator.resumeInterrupted()
    }
}
