package com.quare.bibleplanner.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveEpisodeDownloads
import com.quare.bibleplanner.core.episodes.domain.usecase.RunInterruptedEpisodeDownload
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.notification.AndroidEpisodeDownloadNotifier
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/*
 * Why: the download itself is the coordinator's, in the app's process, so a worker Android stops leaves it running;
 * the worker only waits for it, and after Android ended the process it resumes it from the bytes kept.
 */
internal class EpisodeDownloadWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params),
    KoinComponent {
    private val runInterruptedDownload: RunInterruptedEpisodeDownload by inject()
    private val observeDownloads: ObserveEpisodeDownloads by inject()
    private val notifier: AndroidEpisodeDownloadNotifier by inject()
    private val logger = Logger.withTag(LOG_TAG)

    // Why: WorkManager requires this for expedited work, which runs as a foreground service before Android 12.
    override suspend fun getForegroundInfo(): ForegroundInfo = notifier.buildForegroundInfo(
        workId = id.toString(),
        progress = 0f,
    )

    override suspend fun doWork(): Result {
        val key = EpisodeDownloadWorkRequests.toKeyOrNull(inputData) ?: return Result.failure()
        // Why: Android 12+ refuses the promotion when the app is in the background; the download goes on anyway.
        val isForeground = suspendRunCatching { setForeground(getForegroundInfo()) }
            .onFailure { throwable -> logger.w(throwable) { "Foreground promotion refused for the episode download" } }
            .isSuccess
        val isStillInterrupted = coroutineScope {
            val progressUpdates = launch {
                if (!isForeground) return@launch
                observeDownloads()
                    .mapNotNull { downloads -> downloads.progressByKey[key] }
                    .distinctUntilChanged()
                    .collect { progress ->
                        suspendRunCatching {
                            setForeground(
                                notifier.buildForegroundInfo(
                                    workId = id.toString(),
                                    progress = progress,
                                ),
                            )
                        }
                    }
            }
            runInterruptedDownload(key).also { progressUpdates.cancel() }
        }
        // Why: a download that lost the connection resumes once the network constraint holds again.
        return if (isStillInterrupted) Result.retry() else Result.success()
    }

    private companion object {
        const val LOG_TAG = "EpisodeDownloadWorker"
    }
}
