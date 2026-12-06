package com.quare.bibleplanner.feature.read.presentation.listening.miniplayer

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.chapterlistening.domain.controller.ChapterListeningController
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningEventModel
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveIsChapterListeningEnabled
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.ChapterListeningPlayerNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.feature.read.presentation.listening.ListeningPlaybackActions
import com.quare.bibleplanner.feature.read.presentation.listening.mapper.ListeningPlayerUiModelMapper
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningMiniPlayerUiEvent
import com.quare.bibleplanner.ui.utils.observe
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.stateIn

/*
 * Why: listening goes on once the reader closes, so the root keeps the mini player over every screen for as long as a
 * chapter plays. The reader draws its own, laid out with its bottom bar, so each root hides this one while a reader
 * shows.
 */
class ListeningMiniPlayerViewModel internal constructor(
    private val controller: ChapterListeningController,
    private val playbackActions: ListeningPlaybackActions,
    private val navigator: Navigator,
    playerUiModelMapper: ListeningPlayerUiModelMapper,
    observeIsChapterListeningEnabled: ObserveIsChapterListeningEnabled,
    trackEvent: TrackEvent,
) : TrackedViewModel<ListeningMiniPlayerUiEvent>(trackEvent) {
    val uiState: StateFlow<ListeningMiniPlayerUiState> = combine(
        observeIsChapterListeningEnabled(),
        controller.state,
    ) { isEnabled, state ->
        ListeningMiniPlayerUiState(
            player = state.session
                ?.takeIf { isEnabled }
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
        stopWhenSwitchedOff(observeIsChapterListeningEnabled)
        observe(controller.events) { event ->
            when (event) {
                ChapterListeningEventModel.SleepTimerEnded -> uiAction.emit(
                    ListeningMiniPlayerUiAction.ShowSleepTimerEnded,
                )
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
    private fun stopWhenSwitchedOff(observeIsChapterListeningEnabled: ObserveIsChapterListeningEnabled) {
        observe(
            observeIsChapterListeningEnabled()
                .distinctUntilChanged()
                .filter { isEnabled -> !isEnabled },
        ) {
            if (controller.state.value.session != null) controller.stop()
        }
    }
}
