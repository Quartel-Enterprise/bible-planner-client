package com.quare.bibleplanner.core.episodes.domain.coordinator

import co.touchlab.kermit.Logger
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
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

internal class EpisodeDownloadCoordinatorImpl(
    private val applicationScope: ApplicationScope,
    private val repository: EpisodeDownloadRepository,
    private val keeper: EpisodeDownloadKeeper,
    private val notifier: EpisodeDownloadNotifier,
    private val trackEvent: TrackEvent,
) : EpisodeDownloadCoordinator {
    private val logger = Logger.withTag(LOG_TAG)
    private val stopTimeout: Duration = 300.milliseconds

    override val isSupported: Boolean get() = repository.isSupported

    override val progressByKey: StateFlow<Map<EpisodeDownloadKeyModel, Float>>
        field = MutableStateFlow<Map<EpisodeDownloadKeyModel, Float>>(emptyMap())

    // Why: a result nobody is watching (the screen was left) is dropped, not kept for the next screen.
    override val events: Flow<EpisodeDownloadEventModel>
        field = MutableSharedFlow<EpisodeDownloadEventModel>(extraBufferCapacity = EVENT_BUFFER)

    private val jobs = MutableStateFlow<Map<EpisodeDownloadKeyModel, Job>>(emptyMap())

    // Why: a download cancelled twice at once is discarded once.
    private val cancelledJobs = MutableStateFlow<Set<Job>>(emptySet())

    // Why: runs before any download, the only time no download of this launch can own files without a row yet.
    private val cleanupJob: Job = applicationScope.launch { repository.removeOrphans() }

    // Why: the last job of each key, cancelled or not, so whatever comes next waits for it to clean up its files.
    private val lastJobs = MutableStateFlow<Map<EpisodeDownloadKeyModel, Job>>(emptyMap())

    override fun start(key: EpisodeDownloadKeyModel): Boolean = start(
        key = key,
        isResumed = false,
    )

    private fun start(
        key: EpisodeDownloadKeyModel,
        isResumed: Boolean,
    ): Boolean {
        if (!isSupported) return false
        var previous: Job? = null
        val job = applicationScope.launch(start = CoroutineStart.LAZY) {
            run(
                key = key,
                previous = previous,
                isResumed = isResumed,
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
            return false
        }
        previous = lastJobs.getAndUpdate { current -> current + (key to job) }[key]
        progressByKey.update { current -> current + (key to 0f) }
        job.start()
        keeper.keep(
            key = key,
            download = job,
            onExpired = {
                pause(
                    key = key,
                    job = job,
                )
            },
        )
        return true
    }

    /*
     * Why: a stopped download keeps its bytes to resume from, which a cancelled one gives up once it has stopped, a
     * paused one too. The discard is the key's last job before the download leaves jobs, so a start waits for it.
     */
    override fun cancel(key: EpisodeDownloadKeyModel) {
        val job = jobs.value[key]
        if (job != null) {
            var isClaimed = false
            cancelledJobs.update { current ->
                isClaimed = job !in current
                if (isClaimed) current + job else current
            }
            if (!isClaimed) return
        }
        var previous: Job? = null
        val discard = applicationScope.launch(start = CoroutineStart.LAZY) {
            // Why: stopping can take seconds (a request the launch just made), which the person shouldn't wait to see.
            notifier.dismiss(key)
            job?.join()
            // Why: a pause being shown ends first, so it can't bring back what the dismissal takes away.
            previous?.join()
            repository.discardInterrupted(key)
            // Why: again once the download stopped, whose last progress or pause may have brought it back.
            notifier.dismiss(key)
        }
        previous = lastJobs.getAndUpdate { current -> current + (key to discard) }[key]
        discard.invokeOnCompletion {
            lastJobs.update { current -> if (current[key] === discard) current - key else current }
            if (job != null) cancelledJobs.update { current -> current - job }
        }
        if (job != null) {
            job.cancel()
            release(
                key = key,
                job = job,
            )
        }
        keeper.forget(key)
        discard.start()
    }

    override suspend fun cancelAndWait(key: EpisodeDownloadKeyModel) {
        cancel(key)
        lastJobs.value[key]?.join()
    }

    override fun resumeInterrupted() {
        if (!isSupported) return
        applicationScope.launch {
            cleanupJob.join()
            val interrupted = suspendRunCatching { repository.fetchInterrupted() }
                .onFailure { throwable -> logger.w(throwable) { "Could not find the stopped downloads" } }
                .getOrNull() ?: return@launch
            notifier.keepOnly(interrupted.toSet() + jobs.value.keys)
            interrupted.forEach { key ->
                start(
                    key = key,
                    isResumed = true,
                )
            }
        }
    }

    override suspend fun runInterrupted(key: EpisodeDownloadKeyModel): Boolean {
        if (!isSupported) return false
        cleanupJob.join()
        // Why: a cancel still discarding the key's bytes must end before the key counts as stopped or not.
        if (key !in jobs.value) lastJobs.value[key]?.join()
        if (key !in jobs.value && repository.isInterrupted(key)) {
            start(
                key = key,
                isResumed = true,
            )
        }
        // Why: a download started again while the last one ended is under way too, so it's waited for as well.
        while (true) {
            val job = jobs.value[key]?.takeUnless(Job::isCompleted) ?: break
            job.join()
        }
        // Why: a download that lost the connection keeps its bytes, also on a network switch that keeps one up.
        return repository.isInterrupted(key)
    }

    /*
     * Why: the download stops without giving up its bytes, so it resumes when the app comes back. Showing it paused is
     * the key's last job meanwhile, so a start or a cancel that comes right after waits for it, or keeps it from showing.
     */
    private suspend fun pause(
        key: EpisodeDownloadKeyModel,
        job: Job,
    ) {
        if (jobs.value[key] !== job) return
        val isShown = CompletableDeferred<Unit>()
        val pause = applicationScope.launch(start = CoroutineStart.LAZY) {
            val ownJob = currentCoroutineContext().job
            // Why: the stopped download writes out its bytes before the system suspends the app; short, as time is up.
            withTimeoutOrNull(stopTimeout) { job.join() }
            // Why: one started again or cancelled meanwhile isn't paused.
            if (lastJobs.value[key] === ownJob) notifier.showPaused(key)
            isShown.complete(Unit)
            job.join()
        }
        pause.invokeOnCompletion {
            lastJobs.update { current -> if (current[key] === pause) current - key else current }
            isShown.complete(Unit)
        }
        lastJobs.update { current -> current + (key to pause) }
        job.cancel()
        release(
            key = key,
            job = job,
        )
        pause.start()
        isShown.await()
    }

    private suspend fun run(
        key: EpisodeDownloadKeyModel,
        previous: Job?,
        isResumed: Boolean,
    ) {
        val ownJob = currentCoroutineContext().job
        try {
            cleanupJob.join()
            // Why: a cancelled download of the same key still removes its files, which must not take the new ones.
            previous?.join()
            // Why: a stopped download may have been cancelled or wiped (a logout) while this one waited to resume.
            if (isResumed && !repository.isInterrupted(key)) return
            notifier.showStarted(key)
            // Why: the audio reports every 64 KB; a whole percent keeps the screens from redrawing for each chunk.
            val result = repository.download(key) { fraction ->
                val rounded = (fraction * PERCENT).roundToInt() / PERCENT
                if (jobs.value[key] === ownJob && progressByKey.value[key] != rounded) {
                    progressByKey.update { current -> current + (key to rounded) }
                    notifier.showProgress(
                        key = key,
                        progress = rounded,
                    )
                }
            }
            if (jobs.value[key] !== ownJob) return
            val isConnectionLost = result is EpisodeDownloadResultModel.Failed && result.failure.isConnectionLost
            // Why: a download the app resumed on its own waits for the connection quietly, keeping its bytes.
            if (!isResumed || !isConnectionLost) {
                report(
                    key = key,
                    result = result,
                )
            }
            // Why: the screens show the end at once, without waiting for what is shown outside the app.
            release(
                key = key,
                job = ownJob,
            )
            when {
                result is EpisodeDownloadResultModel.Success -> notifier.showComplete(key)
                isConnectionLost -> notifier.showPaused(key)
                else -> notifier.showFailed(key)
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
        if (isOwner) progressByKey.update { current -> current - key }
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
        const val LOG_TAG = "EpisodeDownloads"
        const val EVENT_BUFFER = 8
        const val PERCENT = 100f
        const val BYTES_PER_MEGABYTE = 1024.0 * 1024.0
        const val NO_STORAGE_REASON = "no_storage"
    }
}
