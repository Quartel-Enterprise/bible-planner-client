package com.quare.bibleplanner.core.episodes.domain.coordinator

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadEventModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadResultModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeDownloadRepository
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.core.utils.locale.toLocaleTag
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

internal class EpisodeDownloadCoordinatorImpl(
    private val applicationScope: ApplicationScope,
    private val repository: EpisodeDownloadRepository,
    private val trackEvent: TrackEvent,
) : EpisodeDownloadCoordinator {
    override val isSupported: Boolean get() = repository.isSupported

    override val progress: StateFlow<Map<EpisodeDownloadKeyModel, Float>>
        field = MutableStateFlow<Map<EpisodeDownloadKeyModel, Float>>(emptyMap())

    // Why: a result nobody is watching (the screen was left) is dropped, not kept for the next screen.
    override val events: Flow<EpisodeDownloadEventModel>
        field = MutableSharedFlow<EpisodeDownloadEventModel>(extraBufferCapacity = EVENT_BUFFER)

    private val jobs = MutableStateFlow<Map<EpisodeDownloadKeyModel, Job>>(emptyMap())

    // Why: runs before any download, the only time no download of this launch can own files without a row yet.
    private val cleanupJob: Job = applicationScope.launch { repository.removeOrphans() }

    // Why: the last job of each key, cancelled or not, so whatever comes next waits for it to clean up its files.
    private val lastJobs = MutableStateFlow<Map<EpisodeDownloadKeyModel, Job>>(emptyMap())

    override fun start(key: EpisodeDownloadKeyModel) {
        if (!isSupported) return
        val previous = lastJobs.value[key]
        val job = applicationScope.launch(start = CoroutineStart.LAZY) {
            run(
                key = key,
                previous = previous,
            )
        }
        var isStarted = false
        jobs.update { current ->
            isStarted = key !in current
            if (isStarted) current + (key to job) else current
        }
        // Why: a job that never starts stays a child of the application's scope until it's cancelled.
        if (!isStarted) {
            job.cancel()
            return
        }
        lastJobs.update { current -> current + (key to job) }
        progress.update { current -> current + (key to 0f) }
        job.start()
    }

    override fun cancel(key: EpisodeDownloadKeyModel) {
        val job = jobs.value[key] ?: return
        job.cancel()
        release(
            key = key,
            job = job,
        )
    }

    override suspend fun cancelAndWait(key: EpisodeDownloadKeyModel) {
        val job = lastJobs.value[key]
        cancel(key)
        job?.join()
    }

    private suspend fun run(
        key: EpisodeDownloadKeyModel,
        previous: Job?,
    ) {
        val ownJob = currentCoroutineContext().job
        try {
            cleanupJob.join()
            // Why: a cancelled download of the same key still removes its files, which must not take the new ones.
            previous?.join()
            // Why: the audio reports every 64 KB; a whole percent keeps the screens from redrawing for each chunk.
            val result = repository.download(key) { fraction ->
                val rounded = (fraction * PERCENT).roundToInt() / PERCENT
                if (jobs.value[key] === ownJob) progress.update { current -> current + (key to rounded) }
            }
            if (jobs.value[key] === ownJob) {
                report(
                    key = key,
                    result = result,
                )
            }
        } finally {
            release(
                key = key,
                job = ownJob,
            )
            lastJobs.update { current -> if (current[key] === ownJob) current - key else current }
        }
    }

    // Why: a download started again after a cancel owns the key, so the cancelled one never clears it.
    private fun release(
        key: EpisodeDownloadKeyModel,
        job: Job,
    ) {
        var isOwner = false
        jobs.update { current ->
            isOwner = current[key] === job
            if (isOwner) current - key else current
        }
        if (isOwner) progress.update { current -> current - key }
    }

    private fun report(
        key: EpisodeDownloadKeyModel,
        result: EpisodeDownloadResultModel,
    ) {
        val params = mapOf(
            AnalyticsParams.BOOK_ID to key.bookId.name.lowercase(),
            AnalyticsParams.EPISODE_NUMBER to key.episode,
            AnalyticsParams.LANGUAGE to key.language.toLocaleTag(),
        )
        when (result) {
            is EpisodeDownloadResultModel.Success -> {
                val sizeMegabytes = (result.download.sizeBytes / BYTES_PER_MEGABYTE).toInt()
                trackEvent(
                    name = AnalyticsEventNames.EPISODE_DOWNLOAD_COMPLETED,
                    params = params + (AnalyticsParams.SIZE_MB to sizeMegabytes),
                )
                events.tryEmit(EpisodeDownloadEventModel.Completed(key))
            }

            is EpisodeDownloadResultModel.Failed -> {
                trackEvent(
                    name = AnalyticsEventNames.EPISODE_DOWNLOAD_FAILED,
                    params = params + (AnalyticsParams.REASON to result.failure.toAnalyticsReason()),
                )
                events.tryEmit(
                    EpisodeDownloadEventModel.Failed(
                        key = key,
                        isNoStorage = false,
                    ),
                )
            }

            EpisodeDownloadResultModel.NoStorage -> {
                trackEvent(
                    name = AnalyticsEventNames.EPISODE_DOWNLOAD_FAILED,
                    params = params + (AnalyticsParams.REASON to NO_STORAGE_REASON),
                )
                events.tryEmit(
                    EpisodeDownloadEventModel.Failed(
                        key = key,
                        isNoStorage = true,
                    ),
                )
            }
        }
    }

    private fun EpisodeFailureModel.toAnalyticsReason(): String = name.lowercase()

    private companion object {
        const val EVENT_BUFFER = 8
        const val PERCENT = 100f
        const val BYTES_PER_MEGABYTE = 1024.0 * 1024.0
        const val NO_STORAGE_REASON = "no_storage"
    }
}
