package com.quare.bibleplanner.feature.episodes.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.chapterlistening.domain.audio.ListeningAudioOwner
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveActiveListeningOwner
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveAreEpisodesAvailable
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.route.EpisodePlayerNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.feature.episodes.presentation.helper.IsEpisodePlayerScreenAvailable
import com.quare.bibleplanner.feature.episodes.presentation.helper.ShownEpisodePlayers
import com.quare.bibleplanner.feature.episodes.presentation.mapper.EpisodeMiniPlayerUiModelMapper
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerControl
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerUiState
import com.quare.bibleplanner.ui.utils.observe
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn

/*
 * Why: an episode goes on once its player closes, so the root keeps its mini player over every screen for as long as
 * it plays. The player draws the controls itself, so this one steps aside while it shows, and for the chapter's mini
 * player while a chapter holds the audio, so at most one of them shows.
 */
class EpisodeMiniPlayerViewModel internal constructor(
    private val playbackController: EpisodePlaybackController,
    private val navigator: Navigator,
    private val appBackStack: AppBackStack,
    private val isPlayerScreenAvailable: IsEpisodePlayerScreenAvailable,
    shownEpisodePlayers: ShownEpisodePlayers,
    uiModelMapper: EpisodeMiniPlayerUiModelMapper,
    observeAreEpisodesAvailable: ObserveAreEpisodesAvailable,
    observeActiveListeningOwner: ObserveActiveListeningOwner,
    trackEvent: TrackEvent,
) : TrackedViewModel<EpisodeMiniPlayerUiEvent>(trackEvent) {
    // Why: one subscription to the remote config for both the state and the switch-off stop.
    private val isEnabled: SharedFlow<Boolean> = observeAreEpisodesAvailable()
        .distinctUntilChanged()
        .shareIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            replay = 1,
        )

    // Why: a value read before the remote config arrives may say off; only a switch from on to off ends a session.
    private var wasEnabled = false

    val uiState: StateFlow<EpisodeMiniPlayerUiState> = combine(
        isEnabled,
        playbackController.state,
        shownEpisodePlayers.observeIsAnyShown(),
        observeActiveListeningOwner(),
    ) { isEnabled, state, isPlayerShown, activeOwner ->
        EpisodeMiniPlayerUiState(
            player = state.session
                ?.takeIf { isEnabled && !isPlayerShown && activeOwner == ListeningAudioOwner.EPISODE }
                ?.let(uiModelMapper::map),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = EpisodeMiniPlayerUiState(player = null),
    )

    // Why: SwiftUI can't collect a Flow; it observes the mini player through this, built only when it asks for it.
    val stateWatcher: FlowWatcher<EpisodeMiniPlayerUiState> by lazy {
        FlowWatcher(
            flow = uiState,
            scope = viewModelScope,
        )
    }

    init {
        stopWhenSwitchedOff()
    }

    override fun handleEvent(event: EpisodeMiniPlayerUiEvent) {
        when (event) {
            EpisodeMiniPlayerUiEvent.OnClick -> onClick()
            EpisodeMiniPlayerUiEvent.OnPlayPauseClick -> onPlayPauseClick()
            EpisodeMiniPlayerUiEvent.OnSkipForwardClick -> playbackController.skipForward()
            EpisodeMiniPlayerUiEvent.OnCloseClick -> playbackController.stop()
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

    /*
     * Why: once the player closes, nothing else stops an episode, so the console's switch turning episodes off mid-way
     * ends it here rather than leaving it playing with its controls hidden.
     */
    private fun stopWhenSwitchedOff() {
        observe(isEnabled) { isEnabled ->
            if (wasEnabled && !isEnabled && playbackController.state.value.session != null) playbackController.stop()
            wasEnabled = isEnabled
        }
    }

    private companion object {
        const val TARGET_PLAYER = "player"
        const val TARGET_PLAYBACK = "playback"
    }
}
