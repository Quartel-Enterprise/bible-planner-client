package com.quare.bibleplanner.feature.episodes.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveEpisodeDownloadEvents
import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveEpisodeDownloads
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.EpisodePlayerNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.observe
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel
import com.quare.bibleplanner.feature.episodes.domain.usecase.ObserveBookSeries
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeAccessGate
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeCountdown
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeEndingTracker
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLinkShareFeedback
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLocaleObserver
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackStarter
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlayerCelebration
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlayerLanguageSwitcher
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlayerLineSeeker
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlayerPlaybackControls
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlayerReferenceOpener
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlayerSavedSettings
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlayerSeriesActions
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlayerVoteActions
import com.quare.bibleplanner.feature.episodes.presentation.helper.ShownEpisodePlayers
import com.quare.bibleplanner.feature.episodes.presentation.helper.findEpisodeOrNull
import com.quare.bibleplanner.feature.episodes.presentation.helper.findNextEpisodeOrNull
import com.quare.bibleplanner.feature.episodes.presentation.helper.findPreviousEpisodeOrNull
import com.quare.bibleplanner.feature.episodes.presentation.helper.isLocked
import com.quare.bibleplanner.feature.episodes.presentation.helper.observeCountdownTarget
import com.quare.bibleplanner.feature.episodes.presentation.helper.observeFailures
import com.quare.bibleplanner.feature.episodes.presentation.helper.observeFrameTicks
import com.quare.bibleplanner.feature.episodes.presentation.mapper.EpisodePlayerUiStateMapper
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeAnalyticsSources
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeEndingModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerInputModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerLineSeekUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerLocalStateModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerSavedSwitchUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerSeriesUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiAction
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/*
 * Why: the player screen of the episode in the shared listening player. It doesn't own the playback: leaving it keeps
 * the episode playing, and it draws whichever episode of its book plays, the next one included.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class EpisodePlayerViewModel internal constructor(
    private val route: EpisodePlayerNavRoute,
    private val playbackController: EpisodePlaybackController,
    private val lineSeeker: EpisodePlayerLineSeeker,
    private val languageSwitcher: EpisodePlayerLanguageSwitcher,
    private val seriesActions: EpisodePlayerSeriesActions,
    private val accessGate: EpisodeAccessGate,
    private val playbackStarter: EpisodePlaybackStarter,
    private val referenceOpener: EpisodePlayerReferenceOpener,
    private val navigator: Navigator,
    private val savedStateHandle: SavedStateHandle,
    private val shownEpisodePlayers: ShownEpisodePlayers,
    private val celebration: EpisodePlayerCelebration,
    private val uiStateMapper: EpisodePlayerUiStateMapper,
    private val linkShareFeedback: EpisodeLinkShareFeedback,
    private val savedSettings: EpisodePlayerSavedSettings,
    private val voteActions: EpisodePlayerVoteActions,
    trackEvent: TrackEvent,
    observeBookSeries: ObserveBookSeries,
    localeObserver: EpisodeLocaleObserver,
    observeIsProUser: ObserveIsProUser,
    observeEpisodeDownloads: ObserveEpisodeDownloads,
    observeEpisodeDownloadEvents: ObserveEpisodeDownloadEvents,
) : TrackedViewModel<EpisodePlayerUiEvent>(trackEvent) {
    // Why: the stage's scenes and elements move between the controller's 200 ms ticks, so they follow a finer one.
    private val frameTick: Duration = 100.milliseconds
    private val playbackControls = EpisodePlayerPlaybackControls(
        playbackController = playbackController,
        trackEvent = trackEvent,
    )

    // Why: a screen left in the background stops ticking a while after nothing draws it.
    private val stopTimeout: Duration = 5.seconds

    private val bookId = BookId.valueOf(route.bookId)

    // Why: the episode played on from this screen is saved, so a restored player shows it rather than the route's.
    private val localState = MutableStateFlow(
        EpisodePlayerLocalStateModel(
            episodeNumber = savedStateHandle[EPISODE_NUMBER_KEY] ?: route.episodeNumber,
            isAudioOnly = false,
            isTranscriptOpen = false,
            isSubtitlesEnabled = true,
            isSpeakerNameShown = false,
            isAutoPlayNextEnabled = true,
            isTheaterModeEnabled = false,
            openSheet = null,
            countdownSeconds = null,
            hasCheckedPlayback = false,
            celebratedHereEpisodeCount = null,
        ),
    )
    private val input = MutableStateFlow<EpisodePlayerInputModel?>(null)
    private val seriesRetryCount = MutableStateFlow(0)
    private val countdown = EpisodeCountdown(viewModelScope) { secondsLeft ->
        localState.update { it.copy(countdownSeconds = secondsLeft) }
    }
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

    // Why: the screen waits for the device's saved choices rather than show or count down on a default.
    private val localWithSaved: Flow<EpisodePlayerLocalStateModel> = savedSettings.applyTo(localState)

    // Why: audio plays on unseen (screen off, background, covered), where no frame is drawn to follow it.
    val uiState: StateFlow<EpisodePlayerUiState> = combine(
        isVisible,
        isShown,
    ) { isAppSeen, isScreenShown -> isAppSeen && isScreenShown != false }
        .distinctUntilChanged()
        .flatMapLatest { isSeen -> if (isSeen) observeUiState() else emptyFlow() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(stopTimeout.inWholeMilliseconds),
            initialValue = EpisodePlayerUiState.Loading(isTheaterModeEnabled = false),
        )

    val uiAction: SharedFlow<EpisodePlayerUiAction>
        field = MutableSharedFlow<EpisodePlayerUiAction>()

    // Why: SwiftUI can't collect a Flow; it observes the screen through these, built only when it asks for them.
    val stateWatcher: FlowWatcher<EpisodePlayerUiState> by lazy { FlowWatcher(uiState, viewModelScope) }
    val actionWatcher: FlowWatcher<EpisodePlayerUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    private fun observeUiState(): Flow<EpisodePlayerUiState> = combine(
        ending,
        playbackController.observeFrameTicks(frameTick),
        input,
        localWithSaved,
        voteActions.observeVote(
            bookId = bookId,
            episodeNumbers = localState.map { local -> local.episodeNumber }.distinctUntilChanged(),
        ),
    ) { latestEnding, _, latestInput, local, vote ->
        uiStateMapper.toUiState(
            bookId = bookId,
            playback = latestEnding.playback,
            position = playbackController.currentPosition,
            input = latestInput,
            local = local,
            vote = vote,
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
                observeEpisodeDownloads(),
            ) { bookSeries, locale, isPro, celebratedCount, downloads ->
                EpisodePlayerInputModel(
                    bookSeries = bookSeries,
                    locale = locale,
                    isPro = isPro,
                    celebratedEpisodeCount = celebratedCount,
                    downloads = downloads,
                )
            },
        ) { latestInput ->
            input.value = latestInput
            startIfNotPlaying(latestInput)
        }
        // Why: a sheet belongs to the episode on screen, so it closes when the episode stops or another one plays.
        observe(observeHasSession()) { hasSession -> if (!hasSession) closeSheet() }
        observe(observeEpisodeDownloadEvents.observeFailures(bookId)) { event ->
            uiAction.emit(EpisodePlayerUiAction.ShowDownloadFailure(event.isNoStorage))
        }
        val countdownTarget = celebration.observeCountdownTarget(
            ending = ending,
            local = localWithSaved,
            input = input,
            bookId = bookId,
        )
        observe(countdownTarget) { nextEpisode ->
            if (nextEpisode == null) countdown.cancel() else startCountdown(nextEpisode)
        }
    }

    override fun handleEvent(event: EpisodePlayerUiEvent) {
        when (event) {
            EpisodePlayerUiEvent.OnSkipForwardClick -> playbackController.skipForward()

            EpisodePlayerUiEvent.OnSkipBackwardClick -> playbackController.skipBackward()

            is EpisodePlayerUiEvent.OnSeek -> playbackController.seekTo(event.positionSeconds.seconds)

            is EpisodePlayerLineSeekUiEvent -> lineSeeker.seekToLine(event.lineNumber)

            is EpisodePlayerUiEvent.OnTimelinePartsToggle,
            is EpisodePlayerUiEvent.OnVolumeChange,
            is EpisodePlayerUiEvent.OnMuteToggle,
            -> Unit

            EpisodePlayerUiEvent.OnRetryClick -> retry()

            EpisodePlayerUiEvent.OnReplayClick -> replay()

            is EpisodePlayerUiEvent.OnAudioOnlyToggle -> localState.update { it.copy(isAudioOnly = event.isEnabled) }

            EpisodePlayerUiEvent.OnTranscriptOpen -> localState.update { it.copy(isTranscriptOpen = true) }

            EpisodePlayerUiEvent.OnTranscriptClose -> localState.update { it.copy(isTranscriptOpen = false) }

            is EpisodePlayerSavedSwitchUiEvent -> viewModelScope.launch { savedSettings.set(event) }

            is EpisodePlayerUiEvent.OnSheetOpen -> localState.update { it.copy(openSheet = event.sheet) }

            EpisodePlayerUiEvent.OnSheetDismiss -> onSheetDismiss()

            is EpisodePlayerUiEvent.OnSubtitlesToggle -> localState.update {
                it.copy(isSubtitlesEnabled = event.isEnabled)
            }

            is EpisodePlayerUiEvent.OnSpeakerNameToggle -> localState.update {
                it.copy(isSpeakerNameShown = event.isEnabled)
            }

            is EpisodePlayerUiEvent.OnLanguageClick -> switchLanguage(event.language)

            is EpisodePlayerUiEvent.OnSpeedChange -> playbackController.setSpeed(event.speed)

            is EpisodePlayerUiEvent.OnSleepTimerClick -> {
                playbackController.setSleepTimer(event.option)
                closeSheet()
            }

            EpisodePlayerUiEvent.OnNextEpisodeClick -> onNeighbourEpisodeClick(
                eventName = AnalyticsEventNames.EPISODE_PLAYER_NEXT_CLICKED,
                findNeighbour = EpisodePlayerInputModel::findNextEpisodeOrNull,
            )

            EpisodePlayerUiEvent.OnPreviousEpisodeClick -> onNeighbourEpisodeClick(
                eventName = AnalyticsEventNames.EPISODE_PLAYER_PREVIOUS_CLICKED,
                findNeighbour = EpisodePlayerInputModel::findPreviousEpisodeOrNull,
            )

            EpisodePlayerUiEvent.OnCountdownCancelClick -> countdown.cancel()

            is EpisodePlayerUiEvent.OnEpisodeRowClick -> onEpisodeRowClick(event.episodeNumber)

            is EpisodePlayerSeriesUiEvent -> withInput { latestInput ->
                seriesActions.handle(
                    event = event,
                    input = latestInput,
                    bookId = bookId,
                )
            }

            is EpisodePlayerUiEvent.OnVoteClick -> voteActions.vote(
                scope = viewModelScope,
                state = uiState.value,
                tapped = event.vote,
            )

            is EpisodePlayerUiEvent.OnReferenceClick -> viewModelScope.launch {
                referenceOpener.open(
                    reference = event.reference,
                    input = input.value,
                )
            }

            is EpisodePlayerUiEvent.OnShownChange -> setShown(event.isShown)

            is EpisodePlayerUiEvent.OnVisibleChange -> isVisible.value = event.isVisible

            EpisodePlayerUiEvent.OnPlayPauseClick,
            is EpisodePlayerUiEvent.OnPictureInPictureChange,
            is EpisodePlayerUiEvent.OnPictureInPictureControlClick,
            -> playbackControls.onEvent(
                event = event,
                session = currentSessionOrNull(),
                bookId = bookId,
                episodeNumber = localState.value.episodeNumber,
                playNext = { onEvent(EpisodePlayerUiEvent.OnNextEpisodeClick) },
            )

            EpisodePlayerUiEvent.OnCloseClick -> navigator.navigateBackFrom(route)

            is EpisodePlayerUiEvent.OnSeriesCompletedShown -> onSeriesCompletedShown(event.episodeCount)

            is EpisodePlayerUiEvent.OnLinkShare -> linkShareFeedback.onShared(event.method)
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

    private fun observeHasSession(): Flow<Boolean> = combine(
        playbackController.state,
        localState.map { local -> local.episodeNumber }.distinctUntilChanged(),
    ) { playback, episodeNumber ->
        playback.session?.isOf(episodeNumber) == true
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
        switchLanguageJob = viewModelScope.launch {
            languageSwitcher.switch(
                session = session,
                details = details,
                language = language,
                isStillPlaying = { currentSessionOrNull()?.episode == session.episode },
            )
        }
    }

    // Why: a locked neighbour opens the paywall through the access gate, as it does from the series.
    private fun onNeighbourEpisodeClick(
        eventName: String,
        findNeighbour: EpisodePlayerInputModel.(Int) -> EpisodeModel?,
    ) {
        val latestInput = input.value ?: return
        val neighbour = latestInput.findNeighbour(localState.value.episodeNumber) ?: return
        trackEvent(
            name = eventName,
            params = mapOf(
                AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
                AnalyticsParams.EPISODE_NUMBER to neighbour.number,
                AnalyticsParams.IS_LOCKED to neighbour.isLocked(latestInput.isPro),
            ),
        )
        playInPlace(
            episode = neighbour,
            latestInput = latestInput,
        )
    }

    // Why: a row of the series switches the episode without leaving the screen, in the language this one plays.
    private fun onEpisodeRowClick(episodeNumber: Int) {
        val latestInput = input.value ?: return
        val episode = latestInput.findEpisodeOrNull(episodeNumber) ?: return
        trackEvent(
            name = AnalyticsEventNames.EPISODE_CLICKED,
            params = mapOf(
                AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
                AnalyticsParams.EPISODE_NUMBER to episode.number,
                AnalyticsParams.IS_LOCKED to episode.isLocked(latestInput.isPro),
                AnalyticsParams.SOURCE to EpisodeAnalyticsSources.EPISODE_PLAYER,
            ),
        )
        val session = currentSessionOrNull()
        if (session?.episode == episodeNumber) {
            // Why: the episode on screen goes on as it is, unless it ended or failed, which a tap plays again.
            when (session.status) {
                EpisodePlaybackStatusModel.FINISHED -> replay()
                EpisodePlaybackStatusModel.UNAVAILABLE -> retry()
                else -> Unit
            }
            return
        }
        playInPlace(
            episode = episode,
            latestInput = latestInput,
        )
    }

    private fun playInPlace(
        episode: EpisodeModel,
        latestInput: EpisodePlayerInputModel,
    ) {
        // Why: a locked episode only opens the paywall, so a countdown or a language switch under way goes on.
        if (episode.isLocked(latestInput.isPro)) {
            viewModelScope.launch {
                accessGate.requestAccess(
                    bookId = bookId,
                    episode = episode,
                    isPro = latestInput.isPro,
                )
            }
            return
        }
        countdown.cancel()
        val language = currentSessionOrNull()?.language
        viewModelScope.launch {
            play(
                episode = episode,
                latestInput = latestInput,
                preferredLanguage = language,
            )
        }
    }

    private fun withInput(action: suspend (EpisodePlayerInputModel) -> Unit) {
        val latestInput = input.value ?: return
        viewModelScope.launch { action(latestInput) }
    }

    private fun startCountdown(next: EpisodeModel) {
        countdown.start {
            val latestInput = input.value ?: return@start
            playInPlace(
                episode = next,
                latestInput = latestInput,
            )
        }
    }

    private companion object {
        const val EPISODE_NUMBER_KEY = "episode_number"
    }
}
