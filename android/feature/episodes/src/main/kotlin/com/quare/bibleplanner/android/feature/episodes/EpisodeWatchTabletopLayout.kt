package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.quare.bibleplanner.android.designsystem.fold.TabletopHalvesLayout
import com.quare.bibleplanner.android.designsystem.fold.WindowFold
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState

private val tabletopPlayButtonSize = 72.dp

/*
 * Why: half open on a table, the half that stands shows only the video and the half lying flat holds what is touched:
 * the bar and real buttons, which leave the video, beside the series.
 */
@Composable
internal fun EpisodeWatchTabletopLayout(
    state: EpisodePlayerUiState,
    fold: WindowFold,
    onFullScreenToggle: () -> Unit,
    controlsShownState: MutableState<Boolean>,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    TabletopHalvesLayout(
        fold = fold,
        yieldsToKeyboard = false,
        // Why: the page's own background fades as it minimizes, and the stage flies over the controls' half.
        containerColor = Color.Transparent,
        readingModifier = Modifier.zIndex(1f),
        reading = {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Box(modifier = Modifier.aspectRatio(STAGE_ASPECT_RATIO)) {
                    EpisodeWatchStageSlotBox(
                        state = state,
                        onFullScreenToggle = onFullScreenToggle,
                        controlsShownState = controlsShownState,
                        onEvent = onEvent,
                        modifier = Modifier.fillMaxSize(),
                        hasControls = false,
                    )
                    /*
                     * Why: the stage has no controls here, so the way out of the player stays over it, inside the
                     * picture where its white arrow reads; a card over the stage draws its own.
                     */
                    if (state is EpisodePlayerUiState.Loaded && !state.isShowingStatusOverlay()) {
                        StageMinimizeButton(
                            onEvent = onEvent,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .episodeMinimizeFade()
                                .padding(6.dp),
                        )
                    }
                }
            }
        },
        controls = {
            val loaded = state as? EpisodePlayerUiState.Loaded ?: return@TabletopHalvesLayout
            Row(
                modifier = Modifier
                    .weight(1f)
                    .episodeMinimizeFade()
                    .padding(
                        start = 24.dp,
                        end = 24.dp,
                        top = 12.dp,
                    ),
                horizontalArrangement = Arrangement.spacedBy(32.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    EpisodeWatchHeadingColumn(state = loaded)
                    // Why: a card over the stage (a failure, the end) brings its own buttons, as in audio only.
                    if (!loaded.isShowingStatusOverlay()) {
                        EpisodeWatchSlider(
                            state = loaded,
                            onEvent = onEvent,
                        )
                        EpisodeWatchTransportRow(
                            state = loaded,
                            playButtonSize = tabletopPlayButtonSize,
                            onEvent = onEvent,
                        )
                    }
                    EpisodeWatchActionsRow(
                        state = loaded,
                        onEvent = onEvent,
                    )
                    EpisodeWatchPartsCard(
                        state = loaded,
                        onEvent = onEvent,
                    )
                }
                EpisodeWatchTabsPanel(
                    state = loaded,
                    onEvent = onEvent,
                    onCloseClick = null,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
        },
    )
}
