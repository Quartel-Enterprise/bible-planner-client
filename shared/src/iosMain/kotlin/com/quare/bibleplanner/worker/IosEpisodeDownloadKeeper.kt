package com.quare.bibleplanner.worker

import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadKeeper
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.usecase.ResumeInterruptedEpisodeDownloads
import kotlinx.coroutines.Job
import kotlinx.coroutines.withTimeoutOrNull
import platform.Foundation.NSNotificationCenter
import platform.UIKit.UIApplicationWillEnterForegroundNotification
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/*
 * Why: as the Bible versions (#608), the shared in-process download asks iOS for background time rather than a
 * background URLSession, so the grant, the shared pictures and the analytics stay in one place. An episode that
 * outlasts that time stops with its bytes kept and resumes on coming back or at the next launch.
 */
internal class IosEpisodeDownloadKeeper(
    private val backgroundTask: IosDownloadBackgroundTask,
) : EpisodeDownloadKeeper {
    private val pauseTimeout: Duration = 300.milliseconds

    override fun keep(
        key: EpisodeDownloadKeyModel,
        download: Job,
        onExpired: () -> Unit,
    ) {
        backgroundTask.keepAppRunningUntil(
            download = download,
            onExpired = {
                onExpired()
                // Why: the stopped download writes out its bytes before iOS suspends the app; short, as time is up.
                withTimeoutOrNull(pauseTimeout) { download.join() }
            },
        )
    }

    override fun forget(key: EpisodeDownloadKeyModel) {
        // Why: the background time ends with the cancelled download on its own.
    }

    companion object {
        fun startResumingInterruptedDownloads(resumeInterrupted: ResumeInterruptedEpisodeDownloads) {
            resumeInterrupted()
            NSNotificationCenter.defaultCenter.addObserverForName(
                name = UIApplicationWillEnterForegroundNotification,
                `object` = null,
                queue = null,
            ) { _ -> resumeInterrupted() }
        }
    }
}
