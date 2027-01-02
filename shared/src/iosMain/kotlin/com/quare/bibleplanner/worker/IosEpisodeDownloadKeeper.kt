package com.quare.bibleplanner.worker

import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadKeeper
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.usecase.ResumeInterruptedEpisodeDownloads
import kotlinx.coroutines.Job
import platform.Foundation.NSNotificationCenter
import platform.UIKit.UIApplicationWillEnterForegroundNotification

/*
 * Why: as the Bible versions (#608), the shared in-process download asks iOS for background time rather than a
 * background URLSession, so the grant, the shared pictures and the analytics stay in one place. An episode that
 * outlasts that time stops with its bytes kept and resumes on coming back or at the next launch.
 */
internal class IosEpisodeDownloadKeeper(
    private val backgroundTask: IosBackgroundTask,
) : EpisodeDownloadKeeper {
    override fun keep(
        key: EpisodeDownloadKeyModel,
        download: Job,
        onExpired: suspend () -> Unit,
    ) {
        backgroundTask.keepAppRunningUntil(
            taskName = TASK_NAME,
            work = download,
            onExpired = onExpired,
        )
    }

    override fun forget(key: EpisodeDownloadKeyModel) {
        // Why: the background time ends with the cancelled download on its own.
    }

    companion object {
        private const val TASK_NAME = "episode_download"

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
