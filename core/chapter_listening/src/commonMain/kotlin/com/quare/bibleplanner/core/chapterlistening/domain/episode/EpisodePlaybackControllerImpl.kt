package com.quare.bibleplanner.core.chapterlistening.domain.episode

import com.quare.bibleplanner.core.chapterlistening.domain.controller.ListeningSleepTimer
import com.quare.bibleplanner.core.chapterlistening.domain.controller.SLEEP_TIMER_COUNTDOWN_KEY
import com.quare.bibleplanner.core.chapterlistening.domain.controller.SLEEP_TIMER_END_OF_EPISODE_KEY
import com.quare.bibleplanner.core.chapterlistening.domain.mapper.toSleepTimerModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.AudioInterruptionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterAudioPlayerEvent
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningEventModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackRequestModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStateModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningAudioSource
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningRemoteCommand
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningTimeModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingArtworkModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingNavigationModel
import com.quare.bibleplanner.core.chapterlistening.domain.repository.ChapterListeningSettingsRepository
import com.quare.bibleplanner.core.chapterlistening.domain.service.ChapterAudioPlayer
import com.quare.bibleplanner.core.chapterlistening.domain.service.ListeningMediaSession
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeImageModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaResultModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeProgressRepository
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodesRepository
import com.quare.bibleplanner.core.user.domain.usecase.ObserveAuthenticatedUserId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

// Why: the player calls back on its own threads, and this state is only touched on the listening scope's main thread.
internal class EpisodePlaybackControllerImpl(
    private val scope: CoroutineScope,
    private val store: EpisodePlaybackStateStore,
    private val audioPlayer: ChapterAudioPlayer,
    private val mediaSession: ListeningMediaSession,
    private val episodesRepository: EpisodesRepository,
    private val progressRepository: EpisodeProgressRepository,
    private val settingsRepository: ChapterListeningSettingsRepository,
    private val sleepTimer: ListeningSleepTimer,
    private val progressSaver: EpisodeProgressSaver,
    private val analyticsTracker: EpisodeListeningAnalyticsTracker,
    private val currentTimestampProvider: CurrentTimestampProvider,
    private val claimAudioFocus: () -> Unit,
    observeAuthenticatedUserId: ObserveAuthenticatedUserId,
) : EpisodePlaybackController {
    private val followTick: Duration = 200.milliseconds
    private val skipInterval: Duration = 15.seconds

    // Why: URLs whose grant ends within this margin are asked for again before playing, so a long pause can resume.
    private val grantRenewalMargin: Duration = 10.minutes

    // Why: an episode stopped this close to its end starts over instead of resuming for a few seconds.
    private val resumeEndMargin: Duration = 5.seconds

    private val unloadedStatuses = setOf(
        EpisodePlaybackStatusModel.PREPARING,
        EpisodePlaybackStatusModel.UNAVAILABLE,
    )

    private val pausableStatuses = setOf(
        EpisodePlaybackStatusModel.PLAYING,
        EpisodePlaybackStatusModel.PREPARING,
        EpisodePlaybackStatusModel.INTERRUPTED,
    )

    private var playbackId = 0
    private var loadJob: Job? = null
    private var followJob: Job? = null
    private var hasRetriedFailure = false
    private var retriedAt: Duration = Duration.ZERO

    // Why: a stream that played this long past a retried failure has recovered, so a later failure is retried again.
    private val recoveryMargin: Duration = 30.seconds

    // Why: until it plays or is sought, a session holds no position of its own, so it must not overwrite a saved one.
    private var hasProgressToSave = false
    private var authenticatedUserId: String? = null

    override val isSupported: Boolean
        get() = audioPlayer.supportsStreaming

    override val state: StateFlow<EpisodePlaybackStateModel> = store.state
    override val events: Flow<ChapterListeningEventModel> = store.events

    override val currentPosition: Duration
        get() {
            val current = store.session ?: return Duration.ZERO
            if (current.status != EpisodePlaybackStatusModel.PLAYING) return current.position
            return audioPlayer.position.coerceIn(Duration.ZERO, current.duration)
        }

    init {
        scope.launch {
            settingsRepository.observe().collect { settings -> applySpeed(settings.speed) }
        }
        scope.launch {
            audioPlayer.events
                .filter { event -> event.playbackId == playbackId }
                .collect(::handlePlayerEvent)
        }
        scope.launch { mediaSession.commands.collect(::handleRemoteCommand) }
        scope.launch { mediaSession.interruptions.collect(::handleInterruption) }
        scope.launch {
            observeAuthenticatedUserId()
                .distinctUntilChanged()
                .collect(::onAuthenticatedUserChanged)
        }
        scope.launch {
            state
                .map(::toNowPlayingOrNull)
                .filterNotNull()
                .distinctUntilChanged()
                .collect(mediaSession::update)
        }
    }

    override fun startEpisode(request: EpisodePlaybackRequestModel) {
        claimAudioFocus()
        store.session?.let(::leave)
        hasRetriedFailure = false
        hasProgressToSave = false
        analyticsTracker.onPlayThroughStarted()
        store.update {
            it.copy(
                session = EpisodePlaybackSessionModel(
                    bookId = request.bookId,
                    episode = request.episode,
                    language = request.language,
                    title = request.title,
                    seriesTitle = request.seriesTitle,
                    media = request.media,
                    position = Duration.ZERO,
                    duration = request.duration,
                    status = if (request.shouldPlay) {
                        EpisodePlaybackStatusModel.PREPARING
                    } else {
                        EpisodePlaybackStatusModel.PAUSED
                    },
                    failure = null,
                    hasEndedBySleepTimer = false,
                ),
            )
        }
        loadJob = scope.launch {
            // Why: the previous episode's last save lands first, so restarting the same episode reads it.
            progressSaver.awaitPending()
            val start = request.startPosition ?: findSavedStart(request)
            // Why: a seek made while the start was looked up wins over it.
            if (!hasProgressToSave) {
                store.updateSession { it.copy(position = start.coerceIn(Duration.ZERO, request.duration)) }
            }
            // Why: an episode started paused only gets its files here, and plays once resumed (even while this runs).
            loadAndPlay(isFetchForced = false)
        }
    }

    override fun togglePlayPause() {
        val current = store.session ?: return
        if (current.isPlaying) pause() else resume()
    }

    override fun seekTo(position: Duration) {
        val current = store.session ?: return
        val target = position.coerceIn(Duration.ZERO, current.duration)
        analyticsTracker.onPlayed(current.copy(position = currentPosition))
        // Why: a paused episode's player moves too, or the system player's seek bar snaps back to the old place.
        if (current.media != null && current.status !in unloadedStatuses) audioPlayer.seekTo(target)
        hasProgressToSave = true
        // Why: playing again after the end, from wherever it was sought to, is a new play-through.
        if (current.status == EpisodePlaybackStatusModel.FINISHED) analyticsTracker.onPlayThroughStarted()
        analyticsTracker.onSought(target)
        val status = if (current.status == EpisodePlaybackStatusModel.FINISHED) {
            EpisodePlaybackStatusModel.PAUSED
        } else {
            current.status
        }
        store.updateSession {
            it.copy(
                position = target,
                status = status,
                hasEndedBySleepTimer = false,
            )
        }
        store.session?.let(progressSaver::saveNow)
    }

    override fun skipForward() {
        seekTo(currentPosition + skipInterval)
    }

    override fun skipBackward() {
        seekTo(currentPosition - skipInterval)
    }

    override fun setSpeed(speed: Float) {
        applySpeed(speed)
        scope.launch { settingsRepository.setSpeed(speed) }
    }

    override fun setSleepTimer(option: ListeningSleepTimerOption) {
        store.setSleepTimer(option.toSleepTimerModel())
        sleepTimer.ensureTicking(::onSleepTimerElapsed)
    }

    override fun stop() {
        tearDown(shouldSaveProgress = true)
    }

    /*
     * Why: on an account change the progress isn't saved, since the row has no owner and would be pushed into
     * the next account once the old one's local data is wiped.
     */
    private fun tearDown(shouldSaveProgress: Boolean) {
        val current = store.session
        current?.let { session -> analyticsTracker.onPlayed(session.copy(position = currentPosition)) }
        loadJob?.cancel()
        followJob?.cancel()
        sleepTimer.cancel()
        progressSaver.stopPeriodic()
        if (shouldSaveProgress && hasProgressToSave) {
            current?.let { session ->
                progressSaver.saveNow(session.copy(position = currentPosition))
            }
        }
        if (!shouldSaveProgress) progressSaver.cancelPendingSave()
        playbackId++
        audioPlayer.release()
        mediaSession.deactivate()
        store.update {
            it.copy(
                session = null,
                sleepTimer = ListeningSleepTimerModel.Off,
            )
        }
    }

    // Why: a chapter that takes the player pauses the episode, which keeps its place and saves it.
    fun onAudioFocusLost() {
        pause()
    }

    private fun pause() {
        val current = store.session ?: return
        if (current.status !in pausableStatuses) return
        // Why: a load in progress goes on, so the saved start it reads is kept; it plays only on PREPARING.
        val position = currentPosition
        analyticsTracker.onPlayed(current.copy(position = position))
        audioPlayer.pause()
        playbackId++
        followJob?.cancel()
        store.updateSession {
            it.copy(
                status = EpisodePlaybackStatusModel.PAUSED,
                position = position,
            )
        }
        progressSaver.stopPeriodic()
        if (hasProgressToSave) store.session?.let(progressSaver::saveNow)
    }

    private fun resume() {
        val current = store.session ?: return
        if (current.isPlaying) return
        claimAudioFocus()
        hasRetriedFailure = false
        // Why: a replay after the end is a new play-through, so its start and milestones count again.
        if (current.status == EpisodePlaybackStatusModel.FINISHED) analyticsTracker.onPlayThroughStarted()
        // Why: one paused or interrupted while it loaded plays when that load ends, rather than loading twice.
        if (loadJob?.isActive == true) {
            store.updateSession {
                it.copy(
                    status = EpisodePlaybackStatusModel.PREPARING,
                    failure = null,
                )
            }
            return
        }
        val start = if (current.status == EpisodePlaybackStatusModel.FINISHED) Duration.ZERO else current.position
        store.updateSession {
            it.copy(
                position = start,
                status = EpisodePlaybackStatusModel.PREPARING,
                failure = null,
                hasEndedBySleepTimer = false,
            )
        }
        loadJob = scope.launch { loadAndPlay(isFetchForced = current.status == EpisodePlaybackStatusModel.UNAVAILABLE) }
    }

    private suspend fun findSavedStart(request: EpisodePlaybackRequestModel): Duration {
        val saved = progressRepository
            .observeBookProgress(request.bookId)
            .first()
            .find { progress -> progress.episode == request.episode && progress.language == request.language }
            ?: return Duration.ZERO
        val position = saved.positionSeconds.seconds
        val isNearEnd = position >= request.duration - resumeEndMargin
        // Why: an episode heard to the end once still resumes where a replay stopped; finishing saves its full length.
        return if (isNearEnd) Duration.ZERO else position
    }

    private suspend fun loadAndPlay(isFetchForced: Boolean) {
        val current = store.session ?: return
        val media = current.media?.takeIf { !isFetchForced && !it.isExpiring() } ?: fetchMedia(current) ?: return
        // Why: a call that began while the files loaded keeps them, and the episode plays once the call ends.
        if (store.session?.status == EpisodePlaybackStatusModel.PREPARING) play(media)
    }

    private suspend fun fetchMedia(current: EpisodePlaybackSessionModel): EpisodeMediaModel? {
        val result = episodesRepository.fetchEpisodeMedia(
            bookId = current.bookId,
            episode = current.episode,
            language = current.language,
        )
        return when (result) {
            is EpisodeMediaResultModel.Success -> {
                store.updateSession { it.copy(media = result.media) }
                result.media
            }

            is EpisodeMediaResultModel.Failed -> {
                markUnavailable(result.failure)
                null
            }
        }
    }

    private fun play(media: EpisodeMediaModel) {
        // Why: a session the system refuses (during a call) leaves the episode paused where it is.
        if (!mediaSession.requestActivation()) {
            store.updateSession { it.copy(status = EpisodePlaybackStatusModel.PAUSED) }
            return
        }
        val id = ++playbackId
        audioPlayer.play(
            source = media.audioFilePath?.let(ListeningAudioSource::File)
                ?: ListeningAudioSource.Stream(media.audioUrl),
            position = store.session?.position ?: Duration.ZERO,
            speed = store.speed,
            playbackId = id,
        )
        store.updateSession {
            it.copy(
                status = EpisodePlaybackStatusModel.PLAYING,
                failure = null,
            )
        }
        hasProgressToSave = true
        store.session?.let(analyticsTracker::onPlaying)
        follow(id)
        progressSaver.startPeriodic()
        sleepTimer.ensureTicking(::onSleepTimerElapsed)
    }

    private fun follow(id: Int) {
        followJob?.cancel()
        followJob = scope.launch {
            while (id == playbackId) {
                delay(followTick)
                if (id != playbackId) break
                val position = audioPlayer.position
                store.updateSession { it.copy(position = position.coerceAtMost(it.duration)) }
                store.session?.let(analyticsTracker::onPlayed)
                forgetRecoveredFailure(position)
            }
        }
    }

    private fun handlePlayerEvent(event: ChapterAudioPlayerEvent) {
        when (event) {
            is ChapterAudioPlayerEvent.Ended -> finish()
            is ChapterAudioPlayerEvent.Failed -> handleFailure(event)
        }
    }

    private fun finish() {
        playbackId++
        followJob?.cancel()
        progressSaver.stopPeriodic()
        val isSleepTimerEnd = store.sleepTimer == ListeningSleepTimerModel.EndOfChapter
        store.updateSession {
            it.copy(
                status = EpisodePlaybackStatusModel.FINISHED,
                position = it.duration,
                hasEndedBySleepTimer = isSleepTimerEnd,
            )
        }
        store.session?.let(analyticsTracker::onPlayed)
        store.session?.let(progressSaver::saveNow)
        if (isSleepTimerEnd) {
            store.setSleepTimer(ListeningSleepTimerModel.Off)
            scope.launch { sleepTimer.end(SLEEP_TIMER_END_OF_EPISODE_KEY) }
        }
    }

    // Why: a downloaded file the player can't read is dropped and the episode streams, keeping its one retry.
    private fun handleFailure(event: ChapterAudioPlayerEvent.Failed) {
        val current = store.session
        if (!event.isFileUnreadable || current?.media?.audioFilePath == null) {
            retryOrFail()
            return
        }
        reload(position = currentPosition) {
            episodesRepository.discardDownloadedMedia(
                bookId = current.bookId,
                episode = current.episode,
                language = current.language,
            )
        }
    }

    /*
     * Why: an expired grant or a dropped connection fails the stream, so the files are asked for again once and the
     * episode resumes where it was; a second failure is shown as unavailable.
     */
    private fun retryOrFail() {
        val position = currentPosition
        if (hasRetriedFailure) {
            store.session?.let { session -> analyticsTracker.onPlayed(session.copy(position = position)) }
            playbackId++
            followJob?.cancel()
            store.updateSession { it.copy(position = position) }
            markUnavailable(EpisodeFailureModel.UNAVAILABLE)
            return
        }
        hasRetriedFailure = true
        retriedAt = position
        reload(position = position) {}
    }

    private fun reload(
        position: Duration,
        beforeFetch: suspend () -> Unit,
    ) {
        store.session?.let { session -> analyticsTracker.onPlayed(session.copy(position = position)) }
        playbackId++
        followJob?.cancel()
        loadJob?.cancel()
        progressSaver.stopPeriodic()
        store.updateSession {
            it.copy(
                position = position,
                status = EpisodePlaybackStatusModel.PREPARING,
            )
        }
        loadJob = scope.launch {
            beforeFetch()
            loadAndPlay(isFetchForced = true)
        }
    }

    private fun forgetRecoveredFailure(position: Duration) {
        if (hasRetriedFailure && position >= retriedAt + recoveryMargin) hasRetriedFailure = false
    }

    private fun markUnavailable(failure: EpisodeFailureModel) {
        progressSaver.stopPeriodic()
        store.updateSession {
            it.copy(
                status = EpisodePlaybackStatusModel.UNAVAILABLE,
                failure = failure,
            )
        }
    }

    // Why: headsets still send next and previous, which skip within the episode; chapter moves mean nothing here.
    private fun handleRemoteCommand(command: ListeningRemoteCommand) {
        when (command) {
            ListeningRemoteCommand.Play -> resume()

            ListeningRemoteCommand.Pause -> pause()

            ListeningRemoteCommand.Stop -> stop()

            // Why: the system player's seek bar is built from the media's own time, as for chapters.
            is ListeningRemoteCommand.SeekTo -> seekTo(command.position)

            ListeningRemoteCommand.NextVerse, ListeningRemoteCommand.SkipForward -> skipForward()

            ListeningRemoteCommand.PreviousVerse, ListeningRemoteCommand.SkipBackward -> skipBackward()

            ListeningRemoteCommand.NextChapter, ListeningRemoteCommand.PreviousChapter -> Unit
        }
    }

    private fun handleInterruption(interruption: AudioInterruptionModel) {
        val current = store.session ?: return
        when (interruption) {
            AudioInterruptionModel.BEGAN -> if (current.isPlaying) interrupt()
            AudioInterruptionModel.ENDED -> if (current.status == EpisodePlaybackStatusModel.INTERRUPTED) resume()
            AudioInterruptionModel.PAUSE_REQUESTED -> pause()
        }
    }

    // Why: the system already paused the audio for a call; the episode resumes on its own once the call ends.
    private fun interrupt() {
        val position = currentPosition
        store.session?.let { session -> analyticsTracker.onPlayed(session.copy(position = position)) }
        playbackId++
        followJob?.cancel()
        progressSaver.stopPeriodic()
        store.updateSession {
            it.copy(
                status = EpisodePlaybackStatusModel.INTERRUPTED,
                position = position,
            )
        }
        // Why: a long call may end with the app killed, and the place it stopped would be lost with it.
        if (hasProgressToSave) store.session?.let(progressSaver::saveNow)
    }

    // Why: the speed is shared with chapter listening, so a change made there reaches a playing episode too.
    private fun applySpeed(speed: Float) {
        if (store.speed == speed) return
        store.update { it.copy(speed = speed) }
        if (store.session?.status == EpisodePlaybackStatusModel.PLAYING) audioPlayer.setSpeed(speed)
    }

    private suspend fun onSleepTimerElapsed() {
        pause()
        sleepTimer.end(SLEEP_TIMER_COUNTDOWN_KEY)
    }

    // Why: another account's episode isn't played on, as chapter listening does on an account change.
    private fun onAuthenticatedUserChanged(userId: String?) {
        val previousUserId = authenticatedUserId
        authenticatedUserId = userId
        if (previousUserId == userId) return
        // Why: the last save belonged to the previous account, so the next account's same save isn't skipped.
        progressSaver.forgetLastSaved()
        if (previousUserId != null) tearDown(shouldSaveProgress = false)
    }

    // Why: the previous episode stops sounding at once, even if the next one then fails to load.
    private fun leave(previous: EpisodePlaybackSessionModel) {
        val position = currentPosition
        analyticsTracker.onPlayed(previous.copy(position = position))
        loadJob?.cancel()
        followJob?.cancel()
        progressSaver.stopPeriodic()
        audioPlayer.pause()
        if (hasProgressToSave) progressSaver.saveNow(previous.copy(position = position))
        playbackId++
    }

    private fun EpisodeMediaModel.isExpiring(): Boolean =
        expiresAtEpochMillis - currentTimestampProvider.getCurrentTimestamp() < grantRenewalMargin.inWholeMilliseconds

    // Why: the system player runs at its own rate, so its time is the episode's divided by the speed, in whole seconds.
    private fun toNowPlayingOrNull(state: EpisodePlaybackStateModel): NowPlayingModel? {
        val current = state.session ?: return null
        val speed = state.speed.toDouble()
        return NowPlayingModel(
            chapterTitle = current.title,
            subtitle = current.seriesTitle,
            verseNumber = null,
            artwork = current.media?.toArtworkOrNull(),
            navigation = NowPlayingNavigationModel.Skip(skipInterval),
            time = ListeningTimeModel(
                elapsed = (current.position / speed).inWholeSeconds.seconds,
                total = current.duration / speed,
            ),
            isAudioLoaded = current.media != null && current.status != EpisodePlaybackStatusModel.PREPARING,
            isPlaying = current.isPlaying,
        )
    }

    // Why: the thumbnail is the episode's cover; an episode without one shows its first scene's picture instead.
    private fun EpisodeMediaModel.toArtworkOrNull(): NowPlayingArtworkModel? {
        val image = thumbnail ?: timeline.scenes.firstOrNull()?.let { scene ->
            EpisodeImageModel(
                url = scene.imageUrl,
                cacheKey = scene.imageCacheKey,
            )
        } ?: return null
        return NowPlayingArtworkModel(
            url = image.url,
            cacheKey = image.cacheKey,
        )
    }
}
