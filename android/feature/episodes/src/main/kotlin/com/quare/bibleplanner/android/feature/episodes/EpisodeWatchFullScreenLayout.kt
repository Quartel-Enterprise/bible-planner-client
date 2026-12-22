package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState

private const val STAGE_WIDTH_WITH_PANEL = 0.6f
private const val PANEL_WIDTH = 0.4f

/*
 * Why: full screen shows only the video, with its controls over it and the title at the top. The list button opens the
 * episodes and the transcript on the right, in 40% of the width, while the video shrinks beside it and keeps playing;
 * the panel's X or a tap on the video closes it. There is no lasting split on a phone on its side: turning it is
 * wanting to see the video big.
 */
@Composable
internal fun EpisodeWatchFullScreenLayout(
    state: EpisodePlayerUiState.Loaded,
    isPanelOpen: Boolean,
    onPanelOpenChange: (Boolean) -> Unit,
    onFullScreenToggle: () -> Unit,
    controlsShownState: MutableState<Boolean>,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    val minimizeState = LocalEpisodeWatchMinimize.current
    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(stageBackground),
    ) {
        Box(
            modifier = Modifier
                .weight(if (isPanelOpen) STAGE_WIDTH_WITH_PANEL else 1f)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center,
        ) {
            EpisodeWatchStageBox(
                state = state,
                isFullScreen = true,
                hasControls = true,
                onFullScreenToggle = onFullScreenToggle,
                controlsShownState = controlsShownState,
                onTheaterModeToggle = null,
                onPanelClick = { onPanelOpenChange(true) },
                onPanelDismiss = if (isPanelOpen) ({ onPanelOpenChange(false) }) else null,
                onEvent = onEvent,
                // Why: the stage's place full screen, where the Picture-in-Picture window shrinks it from.
                modifier = Modifier
                    .onGloballyPositioned { coordinates ->
                        minimizeState.stageBounds = Rect(
                            offset = coordinates.positionInRoot(),
                            size = coordinates.size.toSize(),
                        )
                    }.then(
                        if (isPanelOpen) {
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(STAGE_ASPECT_RATIO)
                        } else {
                            Modifier.fillMaxSize()
                        },
                    ),
                overlayModifier = if (isPanelOpen) {
                    Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start))
                } else {
                    Modifier.safeDrawingPadding()
                },
            )
        }
        if (isPanelOpen) {
            Surface(
                modifier = Modifier
                    .weight(PANEL_WIDTH)
                    .fillMaxHeight(),
                color = MaterialTheme.colorScheme.surface,
            ) {
                EpisodeWatchTabsPanel(
                    state = state,
                    onEvent = onEvent,
                    onCloseClick = { onPanelOpenChange(false) },
                    modifier = Modifier
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.End + WindowInsetsSides.Vertical),
                        ).padding(top = 12.dp),
                )
            }
        }
    }
}
