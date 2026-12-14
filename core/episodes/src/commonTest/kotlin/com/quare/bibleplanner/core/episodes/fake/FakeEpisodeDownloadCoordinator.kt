package com.quare.bibleplanner.core.episodes.fake

import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadCoordinator
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadEventModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

// Records every start and cancel in calls, which a test may share with a repository fake to check their order.
internal class FakeEpisodeDownloadCoordinator(
    override val isSupported: Boolean,
    private val calls: MutableList<String>,
) : EpisodeDownloadCoordinator {
    override val progress = MutableStateFlow<Map<EpisodeDownloadKeyModel, Float>>(emptyMap())
    override val events = MutableSharedFlow<EpisodeDownloadEventModel>()

    override fun start(key: EpisodeDownloadKeyModel) {
        calls += "start $key"
    }

    override fun cancel(key: EpisodeDownloadKeyModel) {
        calls += "cancel $key"
    }

    override suspend fun cancelAndWait(key: EpisodeDownloadKeyModel) {
        cancel(key)
    }
}
