package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.fold.TabletopHalvesLayout
import com.quare.bibleplanner.android.designsystem.fold.WindowFold
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState

private const val AUDIO_COLUMN_WEIGHT = 1.15f
private val audioPlayButtonSize = 60.dp
private val tabletopPlayButtonSize = 72.dp
private val statusCardShape = RoundedCornerShape(16.dp)

/*
 * Why: audio only has no video to fill a phone on its side with, so the episode, its bar and its buttons take the left
 * and the episodes and transcript tabs the right.
 */
@Composable
internal fun EpisodeWatchAudioLandscapeLayout(
    state: EpisodePlayerUiState.Loaded,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(
                start = 24.dp,
                end = 24.dp,
                top = 12.dp,
            ),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(AUDIO_COLUMN_WEIGHT)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AudioOnlyHeaderRow(onEvent = onEvent)
            EpisodeWatchHeadingColumn(state = state)
            // Why: loading, a failure and the end bring their own buttons, in the stage's card, as on the page.
            if (state.isShowingStatusOverlay()) {
                StageFrameBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(STAGE_ASPECT_RATIO)
                        .clip(statusCardShape),
                ) {
                    StageStatusOverlay(
                        state = state,
                        onEvent = onEvent,
                        contentModifier = Modifier,
                    )
                }
            } else {
                EpisodeWatchSlider(
                    state = state,
                    onEvent = onEvent,
                )
                EpisodeWatchTransportRow(
                    state = state,
                    playButtonSize = audioPlayButtonSize,
                    onEvent = onEvent,
                )
            }
            EpisodeWatchActionsRow(
                state = state,
                onEvent = onEvent,
                modifier = Modifier.padding(bottom = 16.dp),
            )
        }
        EpisodeWatchTabsPanel(
            state = state,
            onEvent = onEvent,
            onCloseClick = null,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        )
    }
}

// Why: minimizing, what plays and the way back to the video, where the stage would have offered them.
@Composable
private fun AudioOnlyHeaderRow(onEvent: (EpisodePlayerUiEvent) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(onClick = { onEvent(EpisodePlayerUiEvent.OnCloseClick) }) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = stringResource(R.string.episode_player_minimize),
            )
        }
        Icon(
            imageVector = Icons.Rounded.Headphones,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = stringResource(R.string.episode_player_audio_only),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = { onEvent(EpisodePlayerUiEvent.OnAudioOnlyToggle(isEnabled = false)) }) {
            Text(text = stringResource(R.string.episode_player_back_to_video))
        }
    }
}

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
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    EpisodeWatchHeadingColumn(state = loaded)
                    EpisodeWatchSlider(
                        state = loaded,
                        onEvent = onEvent,
                    )
                    EpisodeWatchTransportRow(
                        state = loaded,
                        playButtonSize = tabletopPlayButtonSize,
                        onEvent = onEvent,
                    )
                    EpisodeWatchActionsRow(
                        state = loaded,
                        onEvent = onEvent,
                        modifier = Modifier.padding(bottom = 16.dp),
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
