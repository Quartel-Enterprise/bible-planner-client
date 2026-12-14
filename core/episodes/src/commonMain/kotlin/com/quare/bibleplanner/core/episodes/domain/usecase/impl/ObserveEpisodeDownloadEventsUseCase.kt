package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadCoordinator
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadEventModel
import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveEpisodeDownloadEvents
import kotlinx.coroutines.flow.Flow

internal class ObserveEpisodeDownloadEventsUseCase(
    private val coordinator: EpisodeDownloadCoordinator,
) : ObserveEpisodeDownloadEvents {
    override fun invoke(): Flow<EpisodeDownloadEventModel> = coordinator.events
}
