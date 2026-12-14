package com.quare.bibleplanner.feature.episodes.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackRequestModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaResultModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodesRepository
import com.quare.bibleplanner.core.episodes.domain.resolver.TimelineResolver
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.EpisodePlayerNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel
import com.quare.bibleplanner.feature.episodes.domain.usecase.ObserveBookSeries
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeAccessGate
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeEndingTracker
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLocaleObserver
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackStarter
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlayerCelebration
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeReferenceRouteFinder
import com.quare.bibleplanner.feature.episodes.presentation.helper.ShownEpisodePlayers
import com.quare.bibleplanner.feature.episodes.presentation.helper.findEpisodeOrNull
import com.quare.bibleplanner.feature.episodes.presentation.helper.findNextEpisodeOrNull
import com.quare.bibleplanner.feature.episodes.presentation.helper.hasEnded
import com.quare.bibleplanner.feature.episodes.presentation.helper.isLocked
import com.quare.bibleplanner.feature.episodes.presentation.mapper.EpisodePlayerUiStateMapper
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeEndingModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerControl
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerInputModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerLocalStateModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerMode
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.ui.utils.observe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit

/*
 * Why: the player screen of the episode in the shared listening player. It doesn't own the playback: leaving it keeps
 * the episode playing, and it draws whichever episode of its book plays, the next one included.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class EpisodePlayerViewModel internal constructor(
    private val route: EpisodePlayerNavRoute,
    private val playbackController: EpisodePlaybackController,
    private val timelineResolver: TimelineResolver,
    private val episodesRepository: EpisodesRepository,
    private val accessGate: EpisodeAccessGate,
    private val playbackStarter: EpisodePlaybackStarter,
    private val referenceRouteFinder: EpisodeReferenceRouteFinder,
    private val navigator: Navigator,
    private val savedStateHandle: SavedStateHandle,
    private val shownEpisodePlayers: ShownEpisodePlayers,
    private val celebration: EpisodePlayerCelebration,
    private val uiStateMapper: EpisodePlayerUiStateMapper,
    trackEvent: TrackEvent,
    observeBookSeries: ObserveBookSeries,
    localeObserver: EpisodeLocaleObserver,
    observeIsProUser: ObserveIsProUser,
) : TrackedViewModel<EpisodePlayerUiEvent>(trackEvent) {
    // Why: the stage's scenes and elements move between the controller's 200 ms ticks, so they follow a finer one.
    private val frameTick: Duration = 100.milliseconds
    private val countdownStep: Duration = 1.seconds

    // Why: a screen left in the background stops ticking a while after nothing draws it.
    private val stopTimeout: Duration = 5.seconds

    private val bookId = BookId.valueOf(route.bookId)

    // Why: the episode played on from this screen is saved, so a restored player shows it rather than the route's.
    private val localState = MutableStateFlow(
        EpisodePlayerLocalStateModel(
            episodeNumber = savedStateHandle[EPISODE_NUMBER_KEY] ?: route.episodeNumber,
            mode = EpisodePlayerMode.VIDEO,
            isSubtitlesEnabled = true,
            isSpeakerNameShown = false,
            openSheet = null,
            countdownSeconds = null,
            hasCheckedPlayback = false,
            celebratedHereEpisodeCount = null,
        ),
    )
    private val input = MutableStateFlow<EpisodePlayerInputModel?>(null)
    private val seriesRetryCount = MutableStateFlow(0)
    private var countdownJob: Job? = null
    private var switchLanguageJob: Job? = null
    private val isVisible = MutableStateFlow(true)

    // Why: null until the screen first reports, so a player not drawn yet is neither covered nor counted as shown.
    private val isShown = MutableStateFlow<Boolean?>(null)
    private val endingTracker = EpisodeEndingTracker(bookId)

    // Why: the playback with the episode seen ending here, which the screen and the countdown both follow.
    private val ending: StateFlow<EpisodeEndingModel> = endingTracker
        .createEnding(
            playback = playbackController.state.value,
            episodeNumber = localState.value.episodeNumber,
        ).let { initial ->
            endingTracker
                .observeEndings(
                    initial = initial,
                    playback = playbackController.state,
                    episodeNumbers = localState.map { local -> local.episodeNumber }.distinctUntilChanged(),
                    isShown = { isShown.value == true },
                ).stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.Eagerly,
                    initialValue = initial,
                )
        }

    /*
     * Why: audio plays on with the screen off, the app in the background or another screen over the player, where no
     * frame is drawn, so the state isn't rebuilt there; showing again rebuilds it at once, in step with the audio.
     */
    val uiState: StateFlow<EpisodePlayerUiState> = combine(
        isVisible,
        isShown,
    ) { isAppSeen, isScreenShown -> isAppSeen && isScreenShown != false }
        .distinctUntilChanged()
        .flatMapLatest { isSeen -> if (isSeen) observeUiState() else emptyFlow() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(stopTimeout.inWholeMilliseconds),
            initialValue = EpisodePlayerUiState.Loading,
        )

    // Why: SwiftUI can't collect a Flow; it observes the screen through this, built only when it asks for it.
    val stateWatcher: FlowWatcher<EpisodePlayerUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    private fun observeUiState(): Flow<EpisodePlayerUiState> = combine(
        ending,
        observeFrameTicks(),
        input,
        localState,
    ) { latestEnding, _, latestInput, local ->
        uiStateMapper.toUiState(
            bookId = bookId,
            playback = latestEnding.playback,
            position = playbackController.currentPosition,
            input = latestInput,
            local = local,
            pendingCelebrationEpisodeCount = celebration.findPendingCelebrationOrNull(
                ending = latestEnding,
                input = latestInput,
                bookId = bookId,
                episodeNumber = local.episodeNumber,
                celebratedHereEpisodeCount = local.celebratedHereEpisodeCount,
            ),
        )
    }

    init {
        observe(
            combine(
                seriesRetryCount.flatMapLatest { observeBookSeries(bookId) },
                localeObserver.observeLocale(),
                observeIsProUser(),
                celebration.observeCelebratedCount(bookId),
            ) { bookSeries, locale, isPro, celebratedCount ->
                EpisodePlayerInputModel(
                    bookSeries = bookSeries,
                    locale = locale,
                    isPro = isPro,
                    celebratedEpisodeCount = celebratedCount,
                )
            },
        ) { latestInput ->
            input.value = latestInput
            startIfNotPlaying(latestInput)
        }
        // Why: a sheet belongs to the episode on screen, so it closes when the episode stops or another one plays.
        observe(observeHasSession()) { hasSession -> if (!hasSession) closeSheet() }
        observe(observeCountdownTarget()) { nextEpisode ->
            if (nextEpisode == null) cancelCountdown() else startCountdown(nextEpisode)
        }
    }

    override fun handleEvent(event: EpisodePlayerUiEvent) {
        when (event) {
            EpisodePlayerUiEvent.OnPlayPauseClick -> onPlayPauseClick()

            EpisodePlayerUiEvent.OnSkipForwardClick -> playbackController.skipForward()

            EpisodePlayerUiEvent.OnSkipBackwardClick -> playbackController.skipBackward()

            is EpisodePlayerUiEvent.OnSeek -> playbackController.seekTo(event.positionSeconds.seconds)

            is EpisodePlayerUiEvent.OnTranscriptLineClick -> seekToLine(event.lineNumber)

            EpisodePlayerUiEvent.OnRetryClick -> retry()

            EpisodePlayerUiEvent.OnReplayClick -> replay()

            is EpisodePlayerUiEvent.OnModeClick -> localState.update { it.copy(mode = event.mode) }

            is EpisodePlayerUiEvent.OnSheetOpen -> localState.update { it.copy(openSheet = event.sheet) }

            EpisodePlayerUiEvent.OnSheetDismiss -> onSheetDismiss()

            is EpisodePlayerUiEvent.OnSubtitlesToggle -> localState.update {
                it.copy(isSubtitlesEnabled = event.isEnabled)
            }

            is EpisodePlayerUiEvent.OnSpeakerNameToggle -> localState.update {
                it.copy(isSpeakerNameShown = event.isEnabled)
            }

            is EpisodePlayerUiEvent.OnLanguageClick -> switchLanguage(event.language)

            is EpisodePlayerUiEvent.OnSpeedClick -> {
                playbackController.setSpeed(event.speed)
                closeSheet()
            }

            is EpisodePlayerUiEvent.OnSleepTimerClick -> {
                playbackController.setSleepTimer(event.option)
                closeSheet()
            }

            EpisodePlayerUiEvent.OnNextEpisodeClick -> onNextEpisodeClick()

            EpisodePlayerUiEvent.OnCountdownCancelClick -> cancelCountdown()

            is EpisodePlayerUiEvent.OnReferenceClick -> openReference(event.reference)

            is EpisodePlayerUiEvent.OnShownChange -> setShown(event.isShown)

            is EpisodePlayerUiEvent.OnVisibleChange -> isVisible.value = event.isVisible

            EpisodePlayerUiEvent.OnCloseClick -> navigator.navigateBackFrom(route)

            is EpisodePlayerUiEvent.OnSeriesCompletedShown -> onSeriesCompletedShown(event.episodeCount)
        }
    }

    private fun setShown(isShown: Boolean) {
        val wasShown = this.isShown.value
        if (wasShown == isShown) return
        this.isShown.value = isShown
        when {
            isShown -> shownEpisodePlayers.show()
            wasShown == true -> shownEpisodePlayers.hide()
        }
    }

    // Why: a screen torn down without its last report must not keep the root's mini player away.
    override fun onCleared() {
        setShown(false)
        super.onCleared()
    }

    // Why: only a playing episode moves, so a paused one doesn't rebuild the state ten times a second.
    private fun observeFrameTicks(): Flow<Unit> = playbackController.state
        .map { playback -> playback.session?.status == EpisodePlaybackStatusModel.PLAYING }
        .distinctUntilChanged()
        .flatMapLatest { isPlaying ->
            if (isPlaying) {
                flow {
                    while (true) {
                        emit(Unit)
                        delay(frameTick)
                    }
                }
            } else {
                flowOf(Unit)
            }
        }

    private fun observeHasSession(): Flow<Boolean> = combine(
        playbackController.state,
        localState.map { local -> local.episodeNumber }.distinctUntilChanged(),
    ) { playback, episodeNumber ->
        playback.session?.isOf(episodeNumber) == true
    }.distinctUntilChanged()

    /*
     * Why: the episode that plays on by itself once this one ends: only a free one to play, so a locked one waits for
     * the person. It follows the series and the subscription too, which may load after the episode ended, and waits
     * for the person to close the series' celebration when this episode completed it.
     */
    private fun observeCountdownTarget(): Flow<EpisodeModel?> = combine(
        ending,
        localState.distinctUntilChanged { old, new ->
            old.episodeNumber == new.episodeNumber &&
                old.celebratedHereEpisodeCount == new.celebratedHereEpisodeCount
        },
        input,
    ) { latestEnding, local, latestInput ->
        val session = latestEnding.playback.session
        val episodeNumber = local.episodeNumber
        val hasEnded = session.hasEnded(
            bookId = bookId,
            episodeNumber = episodeNumber,
        ) &&
            session?.hasEndedBySleepTimer == false
        val isHeld = celebration.isCountdownHeld(
            ending = latestEnding,
            input = latestInput,
            bookId = bookId,
            episodeNumber = episodeNumber,
            celebratedHereEpisodeCount = local.celebratedHereEpisodeCount,
        )
        latestInput
            ?.takeIf { hasEnded && !isHeld }
            ?.findNextEpisodeOrNull(episodeNumber)
            ?.takeUnless { next -> next.isLocked(latestInput.isPro) }
    }.distinctUntilChanged()

    // Why: a dialog closed by its button and then by the system reports twice; the celebration is saved once.
    private fun onSeriesCompletedShown(episodeCount: Int) {
        if ((localState.value.celebratedHereEpisodeCount ?: 0) >= episodeCount) return
        localState.update { it.copy(celebratedHereEpisodeCount = episodeCount) }
        celebration.markShown(
            bookId = bookId,
            episodeCount = episodeCount,
        )
    }

    private fun currentSessionOrNull(): EpisodePlaybackSessionModel? = playbackController.state.value.session
        ?.takeIf { session -> session.isOf(localState.value.episodeNumber) }

    private fun EpisodePlaybackSessionModel.isOf(episodeNumber: Int): Boolean =
        bookId == this@EpisodePlayerViewModel.bookId && episode == episodeNumber

    /*
     * Why: a player restored after the app was closed finds nothing playing, so it starts its episode itself; a loaded
     * series without that episode is checked too, so the screen offers to play it again instead of loading forever.
     */
    private suspend fun startIfNotPlaying(latestInput: EpisodePlayerInputModel) {
        if (localState.value.hasCheckedPlayback || latestInput.bookSeries !is BookSeriesModel.Loaded) return
        localState.update { it.copy(hasCheckedPlayback = true) }
        val episode = latestInput.findEpisodeOrNull(localState.value.episodeNumber) ?: return
        if (currentSessionOrNull() != null) return
        play(
            episode = episode,
            latestInput = latestInput,
            preferredLanguage = null,
        )
    }

    private suspend fun play(
        episode: EpisodeModel,
        latestInput: EpisodePlayerInputModel,
        preferredLanguage: Language?,
    ) {
        // Why: a language switch still fetching its line would otherwise restart the episode this one replaces.
        switchLanguageJob?.cancel()
        val isAllowed = accessGate.requestAccess(
            bookId = bookId,
            episode = episode,
            isPro = latestInput.isPro,
        )
        val isInPlayer = isAllowed && playbackStarter.start(
            bookId = bookId,
            seriesTitle = latestInput.locale.bookNames[bookId] ?: bookId.name,
            episode = episode,
            appLanguage = latestInput.locale.language,
            preferredLanguage = preferredLanguage,
        )
        if (isInPlayer) {
            savedStateHandle[EPISODE_NUMBER_KEY] = episode.number
            localState.update {
                it.copy(
                    episodeNumber = episode.number,
                    countdownSeconds = null,
                )
            }
        }
    }

    /*
     * Why: only an episode that failed to load is loaded again, so a second tap while it loads doesn't pause it; a
     * stopped episode is started again, and a series that couldn't load is asked for again first.
     */
    private fun retry() {
        val session = currentSessionOrNull()
        if (session != null) {
            if (session.status == EpisodePlaybackStatusModel.UNAVAILABLE) playbackController.togglePlayPause()
            return
        }
        val latestInput = input.value
        val episode = latestInput?.findEpisodeOrNull(localState.value.episodeNumber)
        if (latestInput == null || episode == null) {
            seriesRetryCount.update { count -> count + 1 }
            return
        }
        viewModelScope.launch {
            play(
                episode = episode,
                latestInput = latestInput,
                preferredLanguage = null,
            )
        }
    }

    // Why: playing a finished episode starts it over; a second tap once it plays again must not pause it.
    private fun replay() {
        if (currentSessionOrNull()?.status == EpisodePlaybackStatusModel.FINISHED) playbackController.togglePlayPause()
    }

    private fun onPlayPauseClick() {
        val session = currentSessionOrNull() ?: return
        val control = if (session.isPlaying) EpisodePlayerControl.PAUSE else EpisodePlayerControl.PLAY
        trackEvent(
            name = AnalyticsEventNames.EPISODE_PLAYER_CONTROL_CLICKED,
            params = mapOf(AnalyticsParams.CONTROL to control),
        )
        playbackController.togglePlayPause()
    }

    private fun seekToLine(lineNumber: Int) {
        val timeline = currentSessionOrNull()?.media?.timeline ?: return
        val start = timelineResolver.startOfLine(
            timeline = timeline,
            lineNumber = lineNumber,
        ) ?: return
        playbackController.seekTo(start.seconds)
    }

    private fun onSheetDismiss() {
        val sheet = localState.value.openSheet ?: return
        trackEvent(
            name = AnalyticsEventNames.EPISODE_PLAYER_SHEET_DISMISSED,
            params = mapOf(AnalyticsParams.TYPE to sheet.key),
        )
        closeSheet()
    }

    private fun closeSheet() {
        localState.update { it.copy(openSheet = null) }
    }

    /*
     * Why: the other language's recording runs at its own pace, so the episode goes back to the line being spoken
     * rather than to the same second; it keeps the second when the line can't be found there. It plays on only if it
     * was playing, and takes the files fetched here so the player doesn't fetch them again.
     */
    private fun switchLanguage(language: Language) {
        closeSheet()
        // Why: a later pick wins over one still fetching its line, so a slow language never overrides the last pick.
        switchLanguageJob?.cancel()
        val session = currentSessionOrNull() ?: return
        if (language == session.language) return
        val details = input.value
            ?.findEpisodeOrNull(session.episode)
            ?.languages
            ?.get(language) ?: return
        val lineNumber = session.media
            ?.timeline
            ?.let { timeline ->
                timelineResolver.findLineAt(
                    timeline = timeline,
                    seconds = playbackController.currentPosition.toDouble(DurationUnit.SECONDS),
                )
            }?.number
        switchLanguageJob = viewModelScope.launch {
            val media = (
                episodesRepository.fetchEpisodeMedia(
                    bookId = bookId,
                    episode = session.episode,
                    language = language,
                ) as? EpisodeMediaResultModel.Success
            )?.media
            // Why: the episode may have moved on (the next one, a stop) while the files were fetched.
            if (currentSessionOrNull()?.episode != session.episode) return@launch
            val lineStart = if (media != null && lineNumber != null) {
                timelineResolver.startOfLine(
                    timeline = media.timeline,
                    lineNumber = lineNumber,
                )
            } else {
                null
            }
            playbackController.startEpisode(
                EpisodePlaybackRequestModel(
                    bookId = bookId,
                    episode = session.episode,
                    language = language,
                    title = details.title,
                    seriesTitle = session.seriesTitle,
                    duration = details.durationSeconds.seconds,
                    startPosition = lineStart?.seconds ?: playbackController.currentPosition,
                    media = media,
                    shouldPlay = session.isPlaying,
                ),
            )
        }
    }

    // Why: a locked next episode opens the paywall through the access gate, as it does from the series.
    private fun onNextEpisodeClick() {
        val latestInput = input.value ?: return
        val next = latestInput.findNextEpisodeOrNull(localState.value.episodeNumber) ?: return
        trackEvent(
            name = AnalyticsEventNames.EPISODE_PLAYER_NEXT_CLICKED,
            params = mapOf(
                AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
                AnalyticsParams.EPISODE_NUMBER to next.number,
                AnalyticsParams.IS_LOCKED to next.isLocked(latestInput.isPro),
            ),
        )
        playNext(
            next = next,
            latestInput = latestInput,
        )
    }

    private fun playNext(
        next: EpisodeModel,
        latestInput: EpisodePlayerInputModel,
    ) {
        cancelCountdown()
        val language = currentSessionOrNull()?.language
        viewModelScope.launch {
            play(
                episode = next,
                latestInput = latestInput,
                preferredLanguage = language,
            )
        }
    }

    private fun startCountdown(next: EpisodeModel) {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            for (secondsLeft in COUNTDOWN_SECONDS downTo 1) {
                localState.update { it.copy(countdownSeconds = secondsLeft) }
                delay(countdownStep)
            }
            val latestInput = input.value ?: return@launch
            playNext(
                next = next,
                latestInput = latestInput,
            )
        }
    }

    private fun cancelCountdown() {
        countdownJob?.cancel()
        countdownJob = null
        localState.update { it.copy(countdownSeconds = null) }
    }

    private fun openReference(reference: String) {
        val bookNames = input.value
            ?.locale
            ?.bookNames
            .orEmpty()
        viewModelScope.launch {
            val readRoute = referenceRouteFinder.findRouteOrNull(
                reference = reference,
                bookNames = bookNames,
            )
            trackEvent(
                name = AnalyticsEventNames.EPISODE_PLAYER_REFERENCE_CLICKED,
                params = readRoute
                    ?.let { safeRoute ->
                        mapOf(
                            AnalyticsParams.BOOK_ID to safeRoute.bookId.lowercase(),
                            AnalyticsParams.CHAPTER_NUMBER to safeRoute.chapterNumber,
                        )
                    }.orEmpty(),
            )
            readRoute?.let(navigator::navigate)
        }
    }

    private companion object {
        const val COUNTDOWN_SECONDS = 5
        const val EPISODE_NUMBER_KEY = "episode_number"
    }
}
