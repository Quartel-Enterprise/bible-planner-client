package com.quare.bibleplanner.core.watch.presentation.episodeplayer

import com.quare.bibleplanner.core.books.util.getBookName
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodeCountdown
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodeListenedActions
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackStarter
import com.quare.bibleplanner.core.chapterlistening.domain.episode.restartIfEnded
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.chapterlistening.domain.model.listeningSpeedOptions
import com.quare.bibleplanner.core.chapterlistening.domain.model.selectedOption
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeCatalogModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.findEpisodeAfterOrNull
import com.quare.bibleplanner.core.episodes.domain.model.isLocked
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeProgressRepository
import com.quare.bibleplanner.core.episodes.domain.resolver.findHeardLanguageOrNull
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.watch.domain.audio.KeepWatchAwake
import com.quare.bibleplanner.core.watch.domain.audio.WatchAudioOutput
import com.quare.bibleplanner.core.watch.domain.model.PhoneDestination
import com.quare.bibleplanner.core.watch.domain.model.WatchEpisodesModel
import com.quare.bibleplanner.core.watch.domain.repository.WatchProStatusRepository
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveWatchEpisodes
import com.quare.bibleplanner.core.watch.domain.usecase.OpenOnPhone
import com.quare.bibleplanner.core.watch.presentation.WatchOutputFlows
import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesUnavailableReason
import com.quare.bibleplanner.core.watch.presentation.episodes.toUnavailableReason
import com.quare.bibleplanner.core.watch.presentation.getNextAfter
import com.quare.bibleplanner.core.watch.presentation.trackAutomatically
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * Why: the shared player holds the session, so leaving this screen doesn't stop the episode, and opening it again on one
 * already loaded goes on with it, still paused if the person only came back to it. The next episode plays here too, so
 * the screen follows its number, not the route's. The countdown to it needs this screen, as on the phone: it is where
 * the person sees it and can cancel it.
 */
class WatchEpisodePlayerPresenter internal constructor(
    private val bookId: BookId,
    private val coroutineScope: CoroutineScope,
    private val controller: EpisodePlaybackController,
    private val watchAudioOutput: WatchAudioOutput,
    private val observeWatchEpisodes: ObserveWatchEpisodes,
    private val watchProStatusRepository: WatchProStatusRepository,
    private val episodeProgressRepository: EpisodeProgressRepository,
    private val keepWatchAwake: KeepWatchAwake,
    private val episodePlaybackStarter: EpisodePlaybackStarter,
    private val episodeListenedActions: EpisodeListenedActions,
    private val watchEpisodePlayerUiStateMapper: WatchEpisodePlayerUiStateMapper,
    private val openOnPhone: OpenOnPhone,
    private val trackEvent: TrackEvent,
    episodeNumber: Int,
    shouldResume: Boolean,
) {
    val uiState: StateFlow<WatchEpisodePlayerUiState>
        field = MutableStateFlow<WatchEpisodePlayerUiState>(WatchEpisodePlayerUiState.Loading)

    // Why: the passage may cover this screen when the player stops, and closing has to wait for its return.
    private val actionChannel = Channel<WatchEpisodePlayerUiAction>(Channel.BUFFERED)
    val uiAction: Flow<WatchEpisodePlayerUiAction> = actionChannel.receiveAsFlow()

    private val localState = MutableStateFlow(
        WatchEpisodePlayerLocalState(
            episodeNumber = episodeNumber,
            request = WatchEpisodeRequest.Loading,
            isCaptionShown = true,
            countdownSeconds = null,
            isNextRefused = false,
        ),
    )

    // Why: null while the series are being asked for.
    private val episodes = MutableStateFlow<WatchEpisodesModel?>(null)
    private val countdown = EpisodeCountdown(coroutineScope) { secondsLeft ->
        localState.update { state -> state.copy(countdownSeconds = secondsLeft) }
    }

    private val outputFlows = WatchOutputFlows(
        watchAudioOutput = watchAudioOutput,
        coroutineScope = coroutineScope,
    )
    private var loadJob: Job? = null
    private var startJob: Job? = null
    private var nextJob: Job? = null

    // Why: the next episode follows in the language of the one that ended, which may not be the app's.
    private var followedLanguage: Language? = null

    init {
        coroutineScope.launch { observeUiState() }
        coroutineScope.launch { closeWhenStopped() }
        coroutineScope.launch { countDownWhenFinished() }
        loadEpisodes()
        start(shouldResume)
    }

    fun onEvent(event: WatchEpisodePlayerUiEvent) {
        event.analytics.trackAutomatically(trackEvent)
        when (event) {
            WatchEpisodePlayerUiEvent.OnConnectHeadphonesClick -> watchAudioOutput.openHeadphoneSettings()

            WatchEpisodePlayerUiEvent.OnUseSpeakerClick -> watchAudioOutput.openSpeakerPicker()

            WatchEpisodePlayerUiEvent.OnPlayPauseClick -> togglePlayPause()

            WatchEpisodePlayerUiEvent.OnSkipBackwardClick -> controller.skipBackward()

            WatchEpisodePlayerUiEvent.OnSkipForwardClick -> controller.skipForward()

            WatchEpisodePlayerUiEvent.OnOutputClick -> watchAudioOutput.openOutputPicker()

            WatchEpisodePlayerUiEvent.OnRetryClick -> retry()

            WatchEpisodePlayerUiEvent.OnSpeedClick -> changeSpeed()

            WatchEpisodePlayerUiEvent.OnSleepTimerClick -> changeSleepTimer()

            is WatchEpisodePlayerUiEvent.OnCaptionToggle -> localState.update { state ->
                state.copy(isCaptionShown = event.isEnabled)
            }

            WatchEpisodePlayerUiEvent.OnCompletedToggle -> toggleCompleted()

            WatchEpisodePlayerUiEvent.OnReadChapterClick -> openChapter()

            WatchEpisodePlayerUiEvent.OnNextClick -> openNext()

            WatchEpisodePlayerUiEvent.OnCountdownCancelClick -> countdown.cancel()

            WatchEpisodePlayerUiEvent.OnDismissClick -> stop()

            WatchEpisodePlayerUiEvent.OnOpenOnPhoneClick -> openProOnPhone()
        }
    }

    private suspend fun observeUiState() {
        combine(
            localState,
            controller.state,
            episodes,
            outputFlows.output,
            // Why: read apart from the series, which are missing without a connection.
            episodeProgressRepository.observeBookProgress(bookId),
        ) { localState, playback, episodes, output, bookProgress ->
            watchEpisodePlayerUiStateMapper.map(
                bookId = bookId,
                localState = localState,
                playback = playback,
                episodes = episodes,
                bookProgress = bookProgress,
                isOutputReady = output.isReady,
                isSpeakerOffered = watchAudioOutput.isSpeakerOffered,
                outputDevice = output.device,
            )
        }.collect { state -> uiState.value = state }
    }

    // Why: the notification, the headset and the sign-out stop the player too, not only this screen.
    private suspend fun closeWhenStopped() {
        localState
            .map { state -> state.episodeNumber.takeIf { state.request == WatchEpisodeRequest.Started } }
            .distinctUntilChanged()
            .collectLatest { startedNumber ->
                if (startedNumber == null) return@collectLatest
                controller.state
                    .map { playback -> playback.session?.isOf(startedNumber) == true }
                    .distinctUntilChanged()
                    .dropWhile { hasSession -> !hasSession }
                    .first { hasSession -> !hasSession }
                nextJob?.cancel()
                emit(WatchEpisodePlayerUiAction.Close)
            }
    }

    // Why: the series can arrive after the episode ended, when it was already loaded as the screen opened.
    private suspend fun countDownWhenFinished() {
        combine(
            localState,
            controller.state,
            episodes,
        ) { localState, playback, episodes ->
            val hasFinished = localState.request == WatchEpisodeRequest.Started &&
                playback.session?.isFinishedByItself(localState.episodeNumber) == true
            episodes
                ?.takeIf { hasFinished }
                ?.findSeriesOrNull(bookId)
                ?.series
                ?.findEpisodeAfterOrNull(localState.episodeNumber)
                ?.let { nextEpisode ->
                    WatchFollowingEpisodeModel(
                        number = nextEpisode.number,
                        isLocked = nextEpisode.isLocked(episodes.isPro),
                    )
                }
        }.distinctUntilChanged().collectLatest { nextEpisode ->
            when {
                nextEpisode == null -> countdown.cancel()

                nextEpisode.isLocked -> {
                    countdown.cancel()
                    keepWatchAwake()
                    // Why: the person may have subscribed meanwhile; the new answer comes back with the series.
                    watchProStatusRepository.fetchIsPro()
                }

                else -> {
                    keepWatchAwake()
                    countdown.start { play(nextEpisode.number) }
                }
            }
        }
    }

    // Why: someone asleep must not be woken by the next episode.
    private fun EpisodePlaybackSessionModel.isFinishedByItself(episodeNumber: Int): Boolean =
        isOf(episodeNumber) && status == EpisodePlaybackStatusModel.FINISHED && !hasEndedBySleepTimer

    private fun loadEpisodes() {
        loadJob?.cancel()
        episodes.value = null
        loadJob = coroutineScope.launch {
            observeWatchEpisodes().collect { latestEpisodes ->
                episodes.value = latestEpisodes.takeUnless { it.catalog == EpisodeCatalogModel.Loading }
            }
        }
    }

    private fun play(episodeNumber: Int) {
        countdown.cancel()
        followedLanguage = findSessionOrNull()?.language
        localState.update { state ->
            state.copy(
                episodeNumber = episodeNumber,
                request = WatchEpisodeRequest.Loading,
                isNextRefused = false,
            )
        }
        start(shouldResume = true)
    }

    private fun start(shouldResume: Boolean) {
        startJob?.cancel()
        startJob = coroutineScope.launch {
            if (findLoadedSessionOrNull() == null) {
                setRequest(WatchEpisodeRequest.Loading)
                setRequest(requestAndPlay(episodes.filterNotNull().first()))
            } else {
                setRequest(WatchEpisodeRequest.Started)
                if (shouldResume) resume()
            }
        }
    }

    // Why: it needs no series, so an episode already loaded goes on without a connection.
    private suspend fun resume() {
        if (findLoadedSessionOrNull()?.isPlaying == true) return
        outputFlows.isReady.first { isReady -> isReady }
        val session = findLoadedSessionOrNull()?.takeUnless(EpisodePlaybackSessionModel::isPlaying) ?: return
        controller.togglePlayPause()
        trackEvent(
            name = AnalyticsEventNames.EPISODE_PLAYBACK_TOGGLED,
            params = createEpisodeParams(session.episode) + mapOf(AnalyticsParams.IS_PLAYING to true),
        )
    }

    private suspend fun requestAndPlay(episodes: WatchEpisodesModel): WatchEpisodeRequest {
        val episodeNumber = localState.value.episodeNumber
        val catalog = episodes.catalog
        if (catalog is EpisodeCatalogModel.Failed) {
            return WatchEpisodeRequest.Failed(catalog.failure.toUnavailableReason())
        }
        val seriesProgress = episodes.findSeriesOrNull(bookId)
        val episode = seriesProgress?.findEpisodeOrNull(episodeNumber)
            ?: return WatchEpisodeRequest.Failed(WatchEpisodesUnavailableReason.UNAVAILABLE)
        /*
         * Why: the server is asked before an episode is refused, since the watch may still take a subscriber for free.
         * One the watch already knows is Pro plays at once: the server refuses the episode itself if that changed.
         */
        if (episode.isLocked(episodes.isPro) && !watchProStatusRepository.fetchIsPro()) {
            trackLocked(episodeNumber)
            return WatchEpisodeRequest.Locked
        }
        setRequest(WatchEpisodeRequest.WaitingForOutput)
        outputFlows.isReady.first { isReady -> isReady }
        val isStarted = episodePlaybackStarter.startAt(
            bookId = bookId,
            seriesTitle = bookId.getBookName(),
            episode = episode,
            appLanguage = episodes.language,
            preferredLanguage = seriesProgress.findHeardLanguageOrNull(episodeNumber) ?: followedLanguage,
            position = null,
        )
        return if (isStarted) {
            WatchEpisodeRequest.Started
        } else {
            WatchEpisodeRequest.Failed(WatchEpisodesUnavailableReason.UNAVAILABLE)
        }
    }

    // Why: an episode missing from the series may have been published after they were fetched.
    private fun retry() {
        val hasFailedRequest = localState.value.request is WatchEpisodeRequest.Failed
        if (hasFailedRequest || episodes.value?.catalog is EpisodeCatalogModel.Failed) loadEpisodes()
        start(shouldResume = true)
    }

    private fun togglePlayPause() {
        val session = findSessionOrNull() ?: return
        trackEvent(
            name = AnalyticsEventNames.EPISODE_PLAYER_CONTROL_CLICKED,
            params = mapOf(AnalyticsParams.CONTROL to if (session.isPlaying) PAUSE_CONTROL else PLAY_CONTROL),
        )
        controller.togglePlayPause()
    }

    private fun changeSpeed() {
        val speed = listeningSpeedOptions.getNextAfter(controller.state.value.speed)
        trackEvent(
            name = AnalyticsEventNames.EPISODE_PLAYER_SPEED_CHANGED,
            params = mapOf(
                AnalyticsParams.SPEED to speed.toDouble(),
                AnalyticsParams.SOURCE to PRESET_SOURCE,
            ),
        )
        controller.setSpeed(speed)
    }

    private fun changeSleepTimer() {
        val option = ListeningSleepTimerOption.entries.getNextAfter(controller.state.value.sleepTimer.selectedOption)
        trackEvent(
            name = AnalyticsEventNames.EPISODE_PLAYER_SLEEP_TIMER_SET,
            params = mapOf(AnalyticsParams.OPTION to option.key),
        )
        controller.setSleepTimer(option)
    }

    private fun toggleCompleted() {
        val state = uiState.value as? WatchEpisodePlayerUiState.Player ?: return
        val language = findSessionOrNull()?.language ?: return
        coroutineScope.launch {
            // Why: leaving the screen right after the tap must not lose the mark.
            withContext(NonCancellable) {
                if (state.isCompleted) {
                    markNotListened(state.episodeNumber)
                } else {
                    episodeListenedActions.markListened(
                        bookId = bookId,
                        episodeNumber = state.episodeNumber,
                        language = language,
                        source = SOURCE_VALUE,
                    )
                }
            }
        }
    }

    private suspend fun markNotListened(episodeNumber: Int) {
        controller.restartIfEnded(
            bookId = bookId,
            episodeNumber = episodeNumber,
        )
        episodeListenedActions.markNotListened(
            bookId = bookId,
            episodeNumber = episodeNumber,
            source = SOURCE_VALUE,
        )
    }

    private fun openChapter() {
        val chapterNumber = (uiState.value as? WatchEpisodePlayerUiState.Player)?.chapterNumber ?: return
        trackEvent(
            name = AnalyticsEventNames.EPISODE_PLAYER_REFERENCE_CLICKED,
            params = mapOf(
                AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
                AnalyticsParams.CHAPTER_NUMBER to chapterNumber,
            ),
        )
        coroutineScope.launch {
            emit(
                WatchEpisodePlayerUiAction.OpenChapter(
                    bookId = bookId,
                    chapterNumber = chapterNumber,
                ),
            )
        }
    }

    /*
     * Why: a second quick tap comes while the next episode is still loading, and would skip it. One that looks locked is
     * asked about before moving, so a refusal leaves the episode playing with its controls.
     */
    private fun openNext() {
        if (localState.value.request != WatchEpisodeRequest.Started || nextJob?.isActive == true) return
        val nextEpisode = findNextEpisodeOrNull() ?: return
        val isLocked = isLockedAsKnown(nextEpisode)
        trackEvent(
            name = AnalyticsEventNames.EPISODE_PLAYER_NEXT_CLICKED,
            params = createEpisodeParams(nextEpisode.number) +
                mapOf(AnalyticsParams.IS_LOCKED to isLocked),
        )
        if (isLocked) playIfAllowed(nextEpisode.number) else play(nextEpisode.number)
    }

    private fun playIfAllowed(nextNumber: Int) {
        val currentNumber = localState.value.episodeNumber
        nextJob = coroutineScope.launch {
            val isPro = watchProStatusRepository.fetchIsPro()
            // Why: the countdown may have gone on to the next one while the server was asked.
            if (localState.value.episodeNumber != currentNumber) return@launch
            if (isPro) {
                play(nextNumber)
            } else {
                trackLocked(nextNumber)
                localState.update { state -> state.copy(isNextRefused = true) }
            }
        }
    }

    // Why: a next episode still being asked about must not start after the player was stopped.
    private fun stop() {
        nextJob?.cancel()
        controller.stop()
    }

    private fun trackLocked(episodeNumber: Int) {
        trackEvent(
            name = AnalyticsEventNames.EPISODE_LOCKED,
            params = createEpisodeParams(episodeNumber) + mapOf(AnalyticsParams.REASON to NOT_PRO_REASON),
        )
    }

    private fun openProOnPhone() {
        coroutineScope.launch {
            emit(WatchEpisodePlayerUiAction.ShowOpenOnPhoneResult(result = openOnPhone(PhoneDestination.PRO)))
        }
    }

    private fun isLockedAsKnown(episode: EpisodeModel): Boolean = episode.isLocked(episodes.value?.isPro == true)

    private fun findNextEpisodeOrNull(): EpisodeModel? = episodes.value
        ?.findSeriesOrNull(bookId)
        ?.series
        ?.findEpisodeAfterOrNull(localState.value.episodeNumber)

    private fun findSessionOrNull(): EpisodePlaybackSessionModel? = controller.state.value.session
        ?.takeIf { session -> session.isOf(localState.value.episodeNumber) }

    private fun findLoadedSessionOrNull(): EpisodePlaybackSessionModel? = findSessionOrNull()
        ?.takeIf { session -> session.status.isLoaded }

    private fun EpisodePlaybackSessionModel.isOf(episodeNumber: Int): Boolean =
        bookId == this@WatchEpisodePlayerPresenter.bookId && episode == episodeNumber

    private fun createEpisodeParams(episodeNumber: Int): Map<String, Any> = mapOf(
        AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
        AnalyticsParams.EPISODE_NUMBER to episodeNumber,
    )

    private fun setRequest(request: WatchEpisodeRequest) {
        localState.update { state -> state.copy(request = request) }
    }

    private suspend fun emit(action: WatchEpisodePlayerUiAction) {
        actionChannel.send(action)
    }

    private companion object {
        const val SOURCE_VALUE = "watch_episode_player"
        const val NOT_PRO_REASON = "not_pro"
        const val PRESET_SOURCE = "preset"
        const val PLAY_CONTROL = "play"
        const val PAUSE_CONTROL = "pause"
    }
}
