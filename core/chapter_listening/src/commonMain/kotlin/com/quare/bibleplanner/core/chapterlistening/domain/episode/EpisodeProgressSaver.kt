package com.quare.bibleplanner.core.chapterlistening.domain.episode

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeProgressRepository
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/*
 * Why: each save is a synced write, so while playing the position is saved every 30 s, and right away only when it
 * matters (pause, seek, finish, stop); a save identical to the last one is skipped.
 */
internal class EpisodeProgressSaver(
    private val scope: CoroutineScope,
    private val progressRepository: EpisodeProgressRepository,
    private val readSession: () -> EpisodePlaybackSessionModel?,
) {
    private val period: Duration = 30.seconds
    private var periodicJob: Job? = null
    private var lastSaved: SavedEpisodeProgress? = null

    // Why: saves run one after the other, so a stale one can't land after a newer one.
    private var lastSaveJob: Job? = null

    fun startPeriodic() {
        periodicJob?.cancel()
        periodicJob = scope.launch {
            while (true) {
                delay(period)
                readSession()?.let { session -> save(session) }
            }
        }
    }

    fun stopPeriodic() {
        periodicJob?.cancel()
    }

    fun saveNow(session: EpisodePlaybackSessionModel) {
        val previous = lastSaveJob
        lastSaveJob = scope.launch {
            previous?.join()
            save(session)
        }
        if (periodicJob?.isActive == true) startPeriodic()
    }

    suspend fun awaitPending() {
        lastSaveJob?.join()
    }

    fun forgetLastSaved() {
        lastSaved = null
    }

    // Why: a save still queued for the previous account must not land once another one is signed in.
    fun cancelPendingSave() {
        lastSaveJob?.cancel()
    }

    private suspend fun save(session: EpisodePlaybackSessionModel) {
        val progress = session.toSavedProgress()
        if (progress == lastSaved) return
        lastSaved = progress
        suspendRunCatching {
            progressRepository.saveProgress(
                bookId = session.bookId,
                episode = session.episode,
                language = session.language,
                positionSeconds = progress.positionSeconds,
                isFinished = progress.isFinished,
            )
        }.onFailure { throwable ->
            Logger.e { "Could not save the progress of episode ${session.episode}: ${throwable.message}" }
            // Why: a save that failed isn't the last one saved, so the same progress is tried again.
            if (lastSaved == progress) lastSaved = null
        }
    }

    // Why: whole seconds, so a save that only moved a few milliseconds counts as the same as the last one.
    private fun EpisodePlaybackSessionModel.toSavedProgress(): SavedEpisodeProgress = SavedEpisodeProgress(
        bookId = bookId,
        episode = episode,
        language = language,
        positionSeconds = position.inWholeSeconds.toDouble(),
        isFinished = status == EpisodePlaybackStatusModel.FINISHED,
    )
}
