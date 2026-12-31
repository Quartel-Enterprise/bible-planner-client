package com.quare.bibleplanner.feature.episodes.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.chapterlistening.domain.audio.ListeningAudioOwner
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.domain.episode.IsEpisodePlayerScreenAvailable
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveActiveListeningOwner
import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.route.EpisodePlayerNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeMiniPlayerPlacementResolver
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeStageChoices
import com.quare.bibleplanner.feature.episodes.presentation.helper.ShownEpisodePlayers
import com.quare.bibleplanner.feature.episodes.presentation.helper.observeFrameTicks
import com.quare.bibleplanner.feature.episodes.presentation.mapper.EpisodeMiniPlayerUiModelMapper
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerControl
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerCorner
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerDragModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerPlacement
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerUiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/*
 * Why: an episode goes on once its player closes, so the root keeps its mini player over every screen for as long as
 * it plays. The player draws the controls itself, so this one steps aside while it shows, and for the chapter's mini
 * player while a chapter holds the audio, so at most one of them shows.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class EpisodeMiniPlayerViewModel internal constructor(
    private val playbackController: EpisodePlaybackController,
    private val navigator: Navigator,
    private val appBackStack: AppBackStack,
    private val isPlayerScreenAvailable: IsEpisodePlayerScreenAvailable,
    private val placementResolver: EpisodeMiniPlayerPlacementResolver,
    uiModelMapper: EpisodeMiniPlayerUiModelMapper,
    shownEpisodePlayers: ShownEpisodePlayers,
    stageChoices: EpisodeStageChoices,
    observeActiveListeningOwner: ObserveActiveListeningOwner,
    appForegroundStateHolder: AppForegroundStateHolder,
    trackEvent: TrackEvent,
) : TrackedViewModel<EpisodeMiniPlayerUiEvent>(trackEvent) {
    private val frameTick: Duration = 100.milliseconds

    // Why: in memory, as the app keeps this ViewModel for its lifetime; a new launch starts at the bottom end again.
    private val placement = MutableStateFlow(
        EpisodeMiniPlayerPlacement(
            corner = EpisodeMiniPlayerCorner.BOTTOM_END,
            isDocked = false,
        ),
    )

    // Why: the place the mini player last showed at, which the state keeps while it hides.
    private var lastShownPlacement: EpisodeMiniPlayerPlacement = placement.value

    private val shownSession: Flow<EpisodePlaybackSessionModel?> = combine(
        playbackController.state,
        shownEpisodePlayers.observeIsAnyShown(),
        observeActiveListeningOwner(),
    ) { state, isPlayerShown, activeOwner ->
        state.session?.takeIf { !isPlayerShown && activeOwner == ListeningAudioOwner.EPISODE }
    }.shareIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        replay = 1,
    )

    /*
     * Why: the card plays the stage's picture, so it follows the position ten times a second, but only while it shows
     * with the app in front: an episode playing on the lock screen draws nothing to follow.
     */
    val uiState: StateFlow<EpisodeMiniPlayerUiState> = combine(
        shownSession.map { session -> session != null }.distinctUntilChanged(),
        appForegroundStateHolder.isForeground,
    ) { isShown, isForeground -> isShown && isForeground }
        .distinctUntilChanged()
        .flatMapLatest { isSeen ->
            combine(
                shownSession,
                placement,
                stageChoices.state,
                if (isSeen) playbackController.observeFrameTicks(frameTick) else flowOf(Unit),
            ) { session, currentPlacement, choices, _ ->
                /*
                 * Why: a hidden mini player keeps the place it left from, so a docked video doesn't spring back to its
                 * corner while it fades out; the undocked one below shows once it comes back.
                 */
                if (session != null) lastShownPlacement = currentPlacement
                EpisodeMiniPlayerUiState(
                    player = session?.let { shown ->
                        uiModelMapper.map(
                            session = shown,
                            position = playbackController.currentPosition,
                            isAudioOnly = choices.isAudioOnly,
                        )
                    },
                    placement = lastShownPlacement,
                )
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = EpisodeMiniPlayerUiState(
                player = null,
                placement = placement.value,
            ),
        )

    /*
     * Why: a docked video comes back to its corner once the mini player hides (the watch page opened, the episode
     * stopped), so the watch page minimizes onto a video and the next episode doesn't start out of sight.
     */
    init {
        shownSession
            .map { session -> session != null }
            .distinctUntilChanged()
            .filter { isShown -> !isShown }
            .onEach { placement.update { current -> current.copy(isDocked = false) } }
            .launchIn(viewModelScope)
    }

    // Why: SwiftUI can't collect a Flow; it observes the mini player through this, built only when it asks for it.
    val stateWatcher: FlowWatcher<EpisodeMiniPlayerUiState> by lazy {
        FlowWatcher(
            flow = uiState,
            scope = viewModelScope,
        )
    }

    override fun handleEvent(event: EpisodeMiniPlayerUiEvent) {
        when (event) {
            EpisodeMiniPlayerUiEvent.OnClick -> onClick()
            EpisodeMiniPlayerUiEvent.OnPlayPauseClick -> onPlayPauseClick()
            EpisodeMiniPlayerUiEvent.OnUnmuteClick -> Unit
            EpisodeMiniPlayerUiEvent.OnCloseClick -> playbackController.stop()
            is EpisodeMiniPlayerUiEvent.OnDragEnd -> onDragEnd(event.drag)
            EpisodeMiniPlayerUiEvent.OnDockedTabClick -> placement.update { current -> current.copy(isDocked = false) }
        }
    }

    // Why: where no UI draws the player screen, the card plays and pauses the episode rather than open a blank page.
    private fun onClick() {
        val session = playbackController.state.value.session ?: return
        val opensPlayer = isPlayerScreenAvailable()
        trackEvent(
            name = AnalyticsEventNames.EPISODE_MINI_PLAYER_CLICKED,
            params = mapOf(
                AnalyticsParams.BOOK_ID to session.bookId.name.lowercase(),
                AnalyticsParams.EPISODE_NUMBER to session.episode,
                AnalyticsParams.TARGET to if (opensPlayer) TARGET_PLAYER else TARGET_PLAYBACK,
            ),
        )
        if (!opensPlayer) {
            playbackController.togglePlayPause()
            return
        }
        /*
         * Why: a player already in the back stack (under the reader it opened) is shown again rather than pushed twice.
         * It draws whichever episode of its book plays, so its route may still name the episode it was opened with.
         */
        val bookId = session.bookId.name
        val openPlayer = appBackStack.entries.value
            .filterIsInstance<EpisodePlayerNavRoute>()
            .lastOrNull { route -> route.bookId == bookId }
        navigator.navigateOrPopTo(
            openPlayer ?: EpisodePlayerNavRoute(
                bookId = bookId,
                episodeNumber = session.episode,
            ),
        )
    }

    // Why: the button plays, pauses, tries a failed episode again or replays an ended one, by the episode's state.
    private fun onPlayPauseClick() {
        val session = playbackController.state.value.session ?: return
        val control = when {
            session.isPlaying -> EpisodeMiniPlayerControl.PAUSE
            session.status == EpisodePlaybackStatusModel.UNAVAILABLE -> EpisodeMiniPlayerControl.RETRY
            session.status == EpisodePlaybackStatusModel.FINISHED -> EpisodeMiniPlayerControl.REPLAY
            else -> EpisodeMiniPlayerControl.PLAY
        }
        trackEvent(
            name = AnalyticsEventNames.EPISODE_MINI_PLAYER_CONTROL_CLICKED,
            params = mapOf(AnalyticsParams.CONTROL to control),
        )
        playbackController.togglePlayPause()
    }

    private fun onDragEnd(drag: EpisodeMiniPlayerDragModel) {
        val resolved = placementResolver.resolve(drag)
        trackEvent(
            name = AnalyticsEventNames.EPISODE_MINI_PLAYER_MOVED,
            params = mapOf(
                AnalyticsParams.CORNER to resolved.corner.analyticsValue,
                AnalyticsParams.IS_DOCKED to resolved.isDocked.toString(),
            ),
        )
        placement.value = resolved
    }

    private companion object {
        const val TARGET_PLAYER = "player"
        const val TARGET_PLAYBACK = "playback"
    }
}
