package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.quare.bibleplanner.android.designsystem.fold.WindowFoldPaneSplit
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState

internal val tabsColumnWidth = 400.dp
private val paneSpacing = 24.dp
private val stageShape = RoundedCornerShape(16.dp)

/*
 * Why: a tablet on its side keeps the video and the episode on the left and, on the right, a column with the episodes
 * and the transcript as tabs. EpisodeWatchTheaterLayout is the same page with the video across both.
 */
@Composable
internal fun EpisodeWatchExpandedLayout(
    state: EpisodePlayerUiState,
    onFullScreenToggle: () -> Unit,
    onTheaterModeToggle: (() -> Unit)?,
    controlsShownState: MutableState<Boolean>,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
            .padding(
                start = paneSpacing,
                end = paneSpacing,
                top = 32.dp,
            ),
        horizontalArrangement = Arrangement.spacedBy(paneSpacing),
    ) {
        StageAndDetailsColumn(
            state = state,
            isStageRounded = true,
            onFullScreenToggle = onFullScreenToggle,
            onTheaterModeToggle = onTheaterModeToggle,
            controlsShownState = controlsShownState,
            onEvent = onEvent,
            modifier = Modifier
                .weight(1f)
                .zIndex(1f),
        )
        TabsPanelOrSpacer(
            state = state,
            onEvent = onEvent,
            modifier = Modifier
                .width(tabsColumnWidth)
                .fillMaxHeight()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
        )
    }
}

/*
 * Why: an unfolded book keeps the video and the episode on one side of the hinge and the tabs column on the other,
 * so nothing lies across it.
 */
@Composable
internal fun EpisodeWatchBookLayout(
    state: EpisodePlayerUiState,
    split: WindowFoldPaneSplit,
    onFullScreenToggle: () -> Unit,
    controlsShownState: MutableState<Boolean>,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)),
    ) {
        StageAndDetailsColumn(
            state = state,
            isStageRounded = false,
            onFullScreenToggle = onFullScreenToggle,
            onTheaterModeToggle = null,
            controlsShownState = controlsShownState,
            onEvent = onEvent,
            modifier = Modifier
                .width(split.startPaneWidth)
                .zIndex(1f),
        )
        Spacer(modifier = Modifier.width(split.foldWidth))
        TabsPanelOrSpacer(
            state = state,
            onEvent = onEvent,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.End),
                ).padding(top = 16.dp),
        )
    }
}

// Why: while the episode loads or after it stops there are no tabs yet, and their place stays empty.
@Composable
private fun TabsPanelOrSpacer(
    state: EpisodePlayerUiState,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    modifier: Modifier,
) {
    if (state is EpisodePlayerUiState.Loaded) {
        EpisodeWatchTabsPanel(
            state = state,
            onEvent = onEvent,
            onCloseClick = null,
            modifier = modifier.episodeMinimizeFade(),
        )
    } else {
        Spacer(modifier = modifier)
    }
}

@Composable
private fun StageAndDetailsColumn(
    state: EpisodePlayerUiState,
    isStageRounded: Boolean,
    onFullScreenToggle: () -> Unit,
    onTheaterModeToggle: (() -> Unit)?,
    controlsShownState: MutableState<Boolean>,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val detailsPadding: Dp = if (isStageRounded) 0.dp else 16.dp
    Column(
        modifier = modifier
            .fillMaxHeight()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        EpisodeWatchStageSlotBox(
            state = state,
            onFullScreenToggle = onFullScreenToggle,
            controlsShownState = controlsShownState,
            onEvent = onEvent,
            isMinimizeDraggable = false,
            onTheaterModeToggle = onTheaterModeToggle,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(STAGE_ASPECT_RATIO)
                .then(if (isStageRounded) Modifier.clip(stageShape) else Modifier),
        )
        if (state is EpisodePlayerUiState.Loaded) {
            EpisodeWatchHeadingColumn(
                state = state,
                modifier = Modifier
                    .episodeMinimizeFade()
                    .padding(horizontal = detailsPadding),
            )
            EpisodeWatchActionsRow(
                state = state,
                onEvent = onEvent,
                // Why: the page's end gap goes under the parts, or under the actions when there are none.
                modifier = Modifier.episodeMinimizeFade().padding(
                    start = detailsPadding,
                    end = detailsPadding,
                    bottom = if (state.timelineParts.isEmpty()) 24.dp else 0.dp,
                ),
            )
            EpisodeWatchPartsCard(
                state = state,
                onEvent = onEvent,
                modifier = Modifier.episodeMinimizeFade().padding(
                    start = detailsPadding,
                    end = detailsPadding,
                    bottom = 24.dp,
                ),
            )
        }
        // Why: the column scrolls under the navigation bar, so its end clears it.
        Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.safeDrawing))
    }
}
