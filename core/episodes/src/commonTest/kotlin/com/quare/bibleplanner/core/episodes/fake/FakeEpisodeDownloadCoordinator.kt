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
    override val progressByKey = MutableStateFlow<Map<EpisodeDownloadKeyModel, Float>>(emptyMap())
    override val events = MutableSharedFlow<EpisodeDownloadEventModel>()

    var isStartAccepted = true

    override fun start(key: EpisodeDownloadKeyModel): Boolean {
        calls += "start $key"
        return isStartAccepted
    }

    override fun cancel(key: EpisodeDownloadKeyModel) {
        calls += "cancel $key"
    }

    override suspend fun cancelAndWait(key: EpisodeDownloadKeyModel) {
        cancel(key)
    }

    override fun resumeInterrupted() {
        calls += "resumeInterrupted"
    }

    var isStillInterrupted = false

    override suspend fun runInterrupted(key: EpisodeDownloadKeyModel): Boolean {
        calls += "runInterrupted $key"
        return isStillInterrupted
    }
}
