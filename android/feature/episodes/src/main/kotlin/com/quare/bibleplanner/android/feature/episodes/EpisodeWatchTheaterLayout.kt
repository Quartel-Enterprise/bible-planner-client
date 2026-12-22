package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.quare.bibleplanner.android.designsystem.layout.rememberRootMiniPlayerHeight
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState

private val contentSpacing = 24.dp
private val stageMinHeight = 200.dp
private val detailsPeekHeight = 104.dp

/*
 * Why: theater mode, a wide window with the video across its width and, under it, the episode beside the tabs column.
 * The whole page scrolls. The tabs keep their own scroll in a panel as tall as the visible page, so the transcript
 * follows the speech without moving the video.
 */
@Composable
internal fun EpisodeWatchTheaterLayout(
    state: EpisodePlayerUiState.Loaded,
    onFullScreenToggle: () -> Unit,
    onTheaterModeToggle: () -> Unit,
    controlsShownState: MutableState<Boolean>,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    val scrollState = rememberScrollState()
    var stageHeight by remember { mutableIntStateOf(0) }
    val panelTopSpacing = with(LocalDensity.current) { watchColumnSpacing.roundToPx() }
    val pageFirstScroll = remember(scrollState, panelTopSpacing) {
        PageFirstScrollConnection(
            pageScrollState = scrollState,
            getPanelTop = { stageHeight + panelTopSpacing },
        )
    }
    Column(modifier = Modifier.fillMaxSize()) {
        EpisodeWatchStatusBarSpacer()
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            /*
             * Why: the page scrolls under the navigation bar, which hides what is behind it. A page opening from the
             * mini player is laid out above both until that leaves, so it counts the mini player's room as its own, or
             * the stage would open small and jump to its size.
             */
            val miniPlayerHeight = rememberRootMiniPlayerHeight()
            val pageHeight = if (miniPlayerHeight > 0.dp) {
                maxHeight + miniPlayerHeight
            } else {
                maxHeight - WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding()
            }
            // Why: a window too short for the whole video keeps room under it, so the episode's title still shows.
            val stageMaxHeight = (pageHeight - detailsPeekHeight).coerceAtLeast(stageMinHeight)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        // Why: over the details, which the stage crosses on its way down to the mini player.
                        .zIndex(1f)
                        .onSizeChanged { stageHeight = it.height }
                        .episodeMinimizeBackground(stageBackground)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                    contentAlignment = Alignment.Center,
                ) {
                    EpisodeWatchStageSlotBox(
                        state = state,
                        onFullScreenToggle = onFullScreenToggle,
                        controlsShownState = controlsShownState,
                        onEvent = onEvent,
                        isMinimizeDraggable = false,
                        onTheaterModeToggle = onTheaterModeToggle,
                        modifier = Modifier
                            .widthIn(max = stageMaxHeight * STAGE_ASPECT_RATIO)
                            .fillMaxWidth()
                            .aspectRatio(STAGE_ASPECT_RATIO),
                    )
                }
                Row(
                    modifier = Modifier
                        .episodeMinimizeFade()
                        // Why: the page scrolls under the navigation bar, so its end clears it.
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                        ).padding(
                            start = contentSpacing,
                            end = contentSpacing,
                            top = watchColumnSpacing,
                        ),
                    horizontalArrangement = Arrangement.spacedBy(contentSpacing),
                ) {
                    EpisodeWatchDetailsSection(
                        state = state,
                        spacing = watchColumnSpacing,
                        onEvent = onEvent,
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = contentSpacing),
                    )
                    EpisodeWatchTabsPanel(
                        state = state,
                        onEvent = onEvent,
                        onCloseClick = null,
                        modifier = Modifier
                            .width(tabsColumnWidth)
                            .height(pageHeight)
                            .nestedScroll(pageFirstScroll),
                    )
                }
            }
        }
    }
}

/*
 * Why: a list inside a scrolling page takes the whole drag first, so the page would only move once the list ended.
 * Going down, the page moves first, until the panel fills it and no further, or a longer column beside it would take
 * the tabs away, so what the list leaves over at its end stops there too; going up, the list returns to its start first.
 */
private class PageFirstScrollConnection(
    private val pageScrollState: ScrollState,
    private val getPanelTop: () -> Int,
) : NestedScrollConnection {
    override fun onPreScroll(
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        if (available.y >= 0f) return Offset.Zero
        val leftToPanelTop = (getPanelTop() - pageScrollState.value).coerceAtLeast(0).toFloat()
        val consumed = pageScrollState.dispatchRawDelta((-available.y).coerceAtMost(leftToPanelTop))
        return Offset(
            x = 0f,
            y = -consumed,
        )
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset = Offset(
        x = 0f,
        y = available.y.coerceAtMost(0f),
    )

    override suspend fun onPostFling(
        consumed: Velocity,
        available: Velocity,
    ): Velocity = Velocity(
        x = 0f,
        y = available.y.coerceAtMost(0f),
    )
}
