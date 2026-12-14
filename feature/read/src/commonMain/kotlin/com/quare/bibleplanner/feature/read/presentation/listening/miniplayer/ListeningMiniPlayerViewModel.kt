package com.quare.bibleplanner.feature.read.presentation.listening.miniplayer

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.chapterlistening.domain.audio.ListeningAudioOwner
import com.quare.bibleplanner.core.chapterlistening.domain.controller.ChapterListeningController
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningEventModel
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveActiveListeningOwner
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveIsChapterListeningEnabled
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.ChapterListeningPlayerNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.feature.read.presentation.listening.ListeningPlaybackActions
import com.quare.bibleplanner.feature.read.presentation.listening.ShownReaders
import com.quare.bibleplanner.feature.read.presentation.listening.mapper.ListeningPlayerUiModelMapper
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningMiniPlayerUiEvent
import com.quare.bibleplanner.ui.utils.observe
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn

/*
 * Why: listening goes on once the reader closes, so the root keeps the mini player over every screen for as long as a
 * chapter plays. The reader draws its own, laid out with its bottom bar, so this one steps aside while a reader shows,
 * and for the episode's mini player while an episode holds the audio.
 */
class ListeningMiniPlayerViewModel internal constructor(
    private val controller: ChapterListeningController,
    private val playbackActions: ListeningPlaybackActions,
    private val navigator: Navigator,
    shownReaders: ShownReaders,
    playerUiModelMapper: ListeningPlayerUiModelMapper,
    observeIsChapterListeningEnabled: ObserveIsChapterListeningEnabled,
    observeActiveListeningOwner: ObserveActiveListeningOwner,
    trackEvent: TrackEvent,
) : TrackedViewModel<ListeningMiniPlayerUiEvent>(trackEvent) {
    // Why: one subscription to the remote config and the version for both the state and the switch-off stop.
    private val isEnabled: SharedFlow<Boolean> = observeIsChapterListeningEnabled()
        .distinctUntilChanged()
        .shareIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            replay = 1,
        )

    // Why: a value read before the remote config arrives may say off; only a switch from on to off ends a session.
    private var wasEnabled = false

    val uiState: StateFlow<ListeningMiniPlayerUiState> = combine(
        isEnabled,
        controller.state,
        shownReaders.observeIsAnyShown(),
        observeActiveListeningOwner(),
    ) { isEnabled, state, isReaderShown, activeOwner ->
        ListeningMiniPlayerUiState(
            player = state.session
                ?.takeIf { isEnabled && !isReaderShown && activeOwner == ListeningAudioOwner.CHAPTER }
                ?.let { session ->
                    playerUiModelMapper.map(
                        session = session,
                        speed = state.settings.speed,
                    )
                },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = ListeningMiniPlayerUiState(player = null),
    )

    val uiAction: SharedFlow<ListeningMiniPlayerUiAction>
        field = MutableSharedFlow<ListeningMiniPlayerUiAction>(extraBufferCapacity = 1)

    // Why: SwiftUI can't collect a Flow; it observes the mini player through these, built only when it asks for them.
    val stateWatcher: FlowWatcher<ListeningMiniPlayerUiState> by lazy {
        FlowWatcher(
            flow = uiState,
            scope = viewModelScope,
        )
    }

    val actionWatcher: FlowWatcher<ListeningMiniPlayerUiAction> by lazy {
        FlowWatcher(
            flow = uiAction,
            scope = viewModelScope,
        )
    }

    init {
        stopWhenSwitchedOff()
        observe(controller.events) { event ->
            when (event) {
                // Why: a reader on screen tells it itself.
                ChapterListeningEventModel.SleepTimerEnded -> if (!shownReaders.isAnyShown) {
                    uiAction.emit(ListeningMiniPlayerUiAction.ShowSleepTimerEnded)
                }
            }
        }
    }

    override fun handleEvent(event: ListeningMiniPlayerUiEvent) {
        playbackActions.handleMiniPlayerEvent(
            event = event,
            scope = viewModelScope,
            openPlayer = { navigator.navigate(ChapterListeningPlayerNavRoute) },
        )
    }

    /*
     * Why: once the reader closes, nothing else stops a session, so the console's switch turning listening off mid-way
     * ends it here rather than leaving it playing with its controls hidden.
     */
    private fun stopWhenSwitchedOff() {
        observe(isEnabled) { isEnabled ->
            if (wasEnabled && !isEnabled && controller.state.value.session != null) controller.stop()
            wasEnabled = isEnabled
        }
    }
}
