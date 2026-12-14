package com.quare.bibleplanner.worker

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkManager
import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadKeeper
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import kotlinx.coroutines.Job

/*
 * Why: the download runs in the app's process either way; the worker keeps that process alive (as a foreground
 * service when Android allows one) and, when Android ends the process anyway, starts it again to resume.
 */
internal class AndroidEpisodeDownloadKeeper(
    context: Context,
) : EpisodeDownloadKeeper {
    private val workManager: WorkManager? by lazy {
        runCatching { WorkManager.getInstance(context) }
            .onFailure { throwable -> Logger.e(throwable) { "WorkManager is unavailable for the episode downloads" } }
            .getOrNull()
    }

    // Why: a worker already waiting for this episode also waits for the download started again.
    override fun keep(
        key: EpisodeDownloadKeyModel,
        download: Job,
        onExpired: () -> Unit,
    ) {
        workManager?.enqueueUniqueWork(
            uniqueWorkName = EpisodeDownloadWorkRequests.getWorkName(key),
            existingWorkPolicy = ExistingWorkPolicy.KEEP,
            request = EpisodeDownloadWorkRequests.create(key),
        )
    }

    override fun forget(key: EpisodeDownloadKeyModel) {
        workManager?.cancelUniqueWork(EpisodeDownloadWorkRequests.getWorkName(key))
    }
}
