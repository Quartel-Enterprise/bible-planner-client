package com.quare.bibleplanner.windows.bridge.screen.downloads

import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadNotifier
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel

internal class WindowsEpisodeDownloadNotifier(
    private val downloads: WindowsDownloads,
) : EpisodeDownloadNotifier {
    override suspend fun showStarted(key: EpisodeDownloadKeyModel) {
        downloads.start(
            id = key.toId(),
            progress = 0f,
        )
    }

    override fun showProgress(
        key: EpisodeDownloadKeyModel,
        progress: Float,
    ) {
        downloads.move(
            id = key.toId(),
            progress = progress,
        )
    }

    // Why: it goes on by itself the next time the app opens, so there is nothing to tell.
    override suspend fun showPaused(key: EpisodeDownloadKeyModel) {
        downloads.stop(key.toId())
    }

    override suspend fun showComplete(key: EpisodeDownloadKeyModel) {
        showEnd(
            key = key,
            isSuccess = true,
        )
    }

    override suspend fun showFailed(key: EpisodeDownloadKeyModel) {
        showEnd(
            key = key,
            isSuccess = false,
        )
    }

    override suspend fun dismiss(key: EpisodeDownloadKeyModel) {
        downloads.stop(key.toId())
        downloads.tell(DownloadsAction.Dismiss(key.toId()))
    }

    override suspend fun keepOnly(keys: Set<EpisodeDownloadKeyModel>) {
        // Why: the taskbar keeps nothing of an earlier launch, and a notification only tells how a download ended.
    }

    override suspend fun dismissAll() {
        downloads.tell(DownloadsAction.DismissEpisodes)
    }

    private fun showEnd(
        key: EpisodeDownloadKeyModel,
        isSuccess: Boolean,
    ) {
        downloads.stop(key.toId())
        downloads.tell(
            DownloadsAction.EpisodeEnded(
                id = key.toId(),
                bookId = key.bookId,
                episode = key.episode,
                isSuccess = isSuccess,
            ),
        )
    }

    private fun EpisodeDownloadKeyModel.toId(): String = "episode-${bookId.name}-$episode-${language.name}"
}
