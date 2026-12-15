package com.quare.bibleplanner.feature.read.presentation.listening.miniplayer

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.chapterlistening.domain.audio.ListeningAudioOwner
import com.quare.bibleplanner.core.chapterlistening.domain.controller.ChapterListeningController
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningEventModel
import com.quare.bibleplanner.core.chapterlistening.domain.switchoff.observeStoppingWhenSwitchedOff
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveActiveListeningOwner
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveIsChapterListeningEnabled
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.ChapterListeningPlayerNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.observe
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.feature.read.presentation.listening.ListeningPlaybackActions
import com.quare.bibleplanner.feature.read.presentation.listening.ShownReaders
import com.quare.bibleplanner.feature.read.presentation.listening.mapper.ListeningPlayerUiModelMapper
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningMiniPlayerUiEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/*
 * Why: listening goes on once the reader closes, so the root keeps the mini player over every screen for as long as a
 * chapter plays. The reader draws its own, laid out with its bottom bar, so this one steps aside while a reader shows,
 * and for the episode's mini player while an episode holds the audio.
 */
class ListeningMiniPlayerViewModel internal constructor(
    private val playbackActions: ListeningPlaybackActions,
    private val navigator: Navigator,
    controller: ChapterListeningController,
    shownReaders: ShownReaders,
    playerUiModelMapper: ListeningPlayerUiModelMapper,
    observeIsChapterListeningEnabled: ObserveIsChapterListeningEnabled,
    observeActiveListeningOwner: ObserveActiveListeningOwner,
    trackEvent: TrackEvent,
) : TrackedViewModel<ListeningMiniPlayerUiEvent>(trackEvent) {
    // Why: once the reader closes, nothing else stops a session, so the switch turning listening off ends it here.
    private val isEnabled: SharedFlow<Boolean> = observeIsChapterListeningEnabled().observeStoppingWhenSwitchedOff(
        scope = viewModelScope,
        hasSession = { controller.state.value.session != null },
        stop = controller::stop,
    )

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
}
