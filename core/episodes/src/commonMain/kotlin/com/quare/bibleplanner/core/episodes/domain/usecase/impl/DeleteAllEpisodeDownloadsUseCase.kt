package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadCoordinator
import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadNotifier
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeDownloadRepository
import com.quare.bibleplanner.core.episodes.domain.usecase.DeleteAllEpisodeDownloads
import com.quare.bibleplanner.core.utils.suspendRunCatching

/*
 * Why: the downloads under way are stopped first, so none writes its files back after they're removed. The ones the app
 * stopped in the middle are cancelled too, so nothing of them stays shown outside the app, but only the ones under way
 * are answered, since they are what the person cancels.
 */
internal class DeleteAllEpisodeDownloadsUseCase(
    private val repository: EpisodeDownloadRepository,
    private val coordinator: EpisodeDownloadCoordinator,
    private val notifier: EpisodeDownloadNotifier,
) : DeleteAllEpisodeDownloads {
    override suspend fun invoke(): List<EpisodeDownloadKeyModel> {
        val underWay = coordinator.progressByKey.value.keys
            .toList()
        // Why: a disk that can't be read must not keep a logout from removing the rest.
        val interrupted = suspendRunCatching { repository.fetchInterrupted() }.getOrDefault(emptyList())
        (underWay + interrupted).distinct().forEach { key -> coordinator.cancelAndWait(key) }
        repository.deleteAll()
        // Why: how a finished download ended may still be shown, for an episode that is no longer on the device.
        notifier.keepOnly(emptySet())
        return underWay
    }
}
