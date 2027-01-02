package com.quare.bibleplanner.notification

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadNotifier
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesResultModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodesRepository
import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

internal class IosEpisodeDownloadNotifier(
    private val liveActivity: IosEpisodeDownloadLiveActivity,
    private val appForegroundStateHolder: AppForegroundStateHolder,
    episodesRepository: Lazy<EpisodesRepository>,
) : EpisodeDownloadNotifier {
    // Why: lazy, since the repository needs the signed in person, whose logout deletes the downloads this notifies of.
    private val episodesRepository: EpisodesRepository by episodesRepository

    // Why: read once per download rather than at each progress update, which can't wait for the disk.
    private val titles = MutableStateFlow<Map<EpisodeDownloadKeyModel, String>>(emptyMap())

    override suspend fun showStarted(key: EpisodeDownloadKeyModel) {
        findTitleOrNull(key)?.let { title -> titles.update { current -> current + (key to title) } }
        liveActivity.showStarted(createEpisode(key))
    }

    override fun showProgress(
        key: EpisodeDownloadKeyModel,
        progress: Float,
    ) {
        liveActivity.showProgress(
            episode = createEpisode(key),
            progress = progress,
        )
    }

    override suspend fun showPaused(key: EpisodeDownloadKeyModel) {
        awaitLiveActivity { onShown ->
            liveActivity.showPaused(
                downloadId = key.toDownloadId(),
                onShown = onShown,
            )
        }
    }

    override suspend fun showComplete(key: EpisodeDownloadKeyModel) {
        showResult(
            key = key,
            isSuccess = true,
        )
    }

    override suspend fun showFailed(key: EpisodeDownloadKeyModel) {
        showResult(
            key = key,
            isSuccess = false,
        )
    }

    override suspend fun dismiss(key: EpisodeDownloadKeyModel) {
        forgetTitle(key)
        awaitLiveActivity { onShown ->
            liveActivity.dismiss(
                downloadId = key.toDownloadId(),
                onShown = onShown,
            )
        }
    }

    override suspend fun keepOnly(keys: Set<EpisodeDownloadKeyModel>) {
        liveActivity.keepOnly(keys.map(EpisodeDownloadKeyModel::toDownloadId))
    }

    override suspend fun dismissAll() {
        liveActivity.dismissAll()
    }

    private fun createEpisode(key: EpisodeDownloadKeyModel): IosEpisodeDownloadModel = IosEpisodeDownloadModel(
        downloadId = key.toDownloadId(),
        bookId = key.bookId.name,
        episodeNumber = key.episode,
        title = titles.value[key],
    )

    // Why: no system notification tells the end of an episode, so a person outside the app finds it on the Lock Screen.
    private suspend fun showResult(
        key: EpisodeDownloadKeyModel,
        isSuccess: Boolean,
    ) {
        forgetTitle(key)
        awaitLiveActivity { onShown ->
            liveActivity.showResult(
                downloadId = key.toDownloadId(),
                isSuccess = isSuccess,
                isKept = !appForegroundStateHolder.isForeground.value,
                onShown = onShown,
            )
        }
    }

    private fun forgetTitle(key: EpisodeDownloadKeyModel) {
        titles.update { current -> current - key }
    }

    private suspend fun findTitleOrNull(key: EpisodeDownloadKeyModel): String? {
        val result = suspendRunCatching { episodesRepository.findSavedSeriesOrNull(key.bookId) }
            .onFailure { throwable -> Logger.w(throwable) { "Could not read the title of the downloading episode" } }
            .getOrNull()
        return (result as? EpisodeSeriesResultModel.Success)
            ?.series
            ?.episodes
            ?.find { episode -> episode.number == key.episode }
            ?.languages
            ?.get(key.language)
            ?.title
    }
}
