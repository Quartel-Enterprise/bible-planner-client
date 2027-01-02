package com.quare.bibleplanner

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.books.domain.BibleVersionDownloaderFacade
import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadCoordinator
import com.quare.bibleplanner.core.episodes.domain.model.toAnalyticsParams
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeDownloadRepository
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.EpisodeSeriesNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.notification.NotificationAnalyticsType
import com.quare.bibleplanner.notification.toEpisodeDownloadKeyOrNull
import com.quare.bibleplanner.worker.IosDownloadBackgroundTask
import kotlinx.coroutines.launch
import org.koin.core.Koin
import org.koin.mp.KoinPlatform

/*
 * Why: called from Swift for the buttons and the taps of the downloads' Live Activities. The actions return once done,
 * since iOS runs the app in the background for a button only until then; on the application's scope, so a button iOS
 * gives up on is still carried out.
 */
object DownloadActions {
    suspend fun pauseBibleVersion(versionId: String) {
        perform { getBibleDownloader().pauseDownload(versionId) }
    }

    suspend fun resumeBibleVersion(versionId: String) {
        perform {
            getBibleDownloader().downloadVersion(versionId)
            get<IosDownloadBackgroundTask>().awaitRequested()
        }
    }

    suspend fun cancelBibleVersion(versionId: String) {
        perform { getBibleDownloader().deleteDownload(versionId) }
    }

    suspend fun resumeEpisode(downloadId: String) {
        val key = downloadId.toEpisodeDownloadKeyOrNull() ?: return
        perform {
            // Why: one left up by an earlier launch may be of a download that ended, which must not start over.
            if (!get<EpisodeDownloadRepository>().isInterrupted(key)) return@perform
            get<EpisodeDownloadCoordinator>().start(key)
            get<IosDownloadBackgroundTask>().awaitRequested()
        }
    }

    suspend fun cancelEpisode(downloadId: String) {
        val key = downloadId.toEpisodeDownloadKeyOrNull() ?: return
        perform {
            get<TrackEvent>()(
                name = AnalyticsEventNames.EPISODE_DOWNLOAD_CANCELLED,
                params = key.toAnalyticsParams(),
            )
            get<EpisodeDownloadCoordinator>().cancelAndWait(key)
        }
    }

    // Why: the series lists the episode with its download, whether it ended, failed or still goes on.
    fun openEpisode(downloadId: String) {
        val key = downloadId.toEpisodeDownloadKeyOrNull() ?: return
        val koin = KoinPlatform.getKoinOrNull() ?: return
        koin.get<TrackEvent>()(
            name = AnalyticsEventNames.NOTIFICATION_OPENED,
            params = mapOf(AnalyticsParams.TYPE to NotificationAnalyticsType.EPISODE_DOWNLOAD),
        )
        koin.get<Navigator>().navigateOrPopTo(EpisodeSeriesNavRoute(key.bookId.name))
    }

    private suspend fun perform(action: suspend Koin.() -> Unit) {
        // Why: a button can wake the app up, and it may reach this before Koin starts.
        val koin = KoinPlatform.getKoinOrNull() ?: return
        // Why: the application's scope has no handler, and an exception nobody catches ends the app on iOS.
        koin
            .get<ApplicationScope>()
            .launch {
                suspendRunCatching { koin.action() }
                    .onFailure { throwable -> Logger.w(throwable) { "Could not carry out a Live Activity's button" } }
            }.join()
    }

    private fun Koin.getBibleDownloader(): BibleVersionDownloaderFacade = get()
}
