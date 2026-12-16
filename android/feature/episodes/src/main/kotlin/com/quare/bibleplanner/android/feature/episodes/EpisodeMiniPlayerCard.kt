package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus

private val progressHeight = 3.dp
private val controlSize = 40.dp
private val controlScrim = Brush.verticalGradient(
    0f to Color.Black.copy(alpha = 0.5f),
    0.6f to Color.Transparent,
)

/*
 * Why: the episode's mini player is the stage itself, playing in a small card at the end of the screen as YouTube's
 * does: play or pause and stop over the video, a thin line for the progress, and a tap anywhere else opens the player.
 */
@Composable
internal fun EpisodeMiniPlayerCard(
    player: EpisodeMiniPlayerUiModel,
    onEvent: (EpisodeMiniPlayerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val baseInsetPx = rememberMiniPlayerBaseInsetPx()
    val openLabel = stringResource(R.string.episode_mini_player_open)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = EpisodeMiniVideoLayout.horizontalPadding,
                vertical = EpisodeMiniVideoLayout.verticalPadding,
            ),
        contentAlignment = Alignment.BottomEnd,
    ) {
        Surface(
            modifier = Modifier
                .width(EpisodeMiniVideoLayout.getWidth(maxWidth + EpisodeMiniVideoLayout.horizontalPadding * 2))
                .aspectRatio(STAGE_ASPECT_RATIO)
                .onGloballyPositioned { coordinates ->
                    EpisodeMiniVideoBounds.report(
                        bounds = Rect(
                            offset = coordinates.positionInRoot(),
                            size = coordinates.size.toSize(),
                        ),
                        windowWidthPx = coordinates
                            .findRootCoordinates()
                            .size.width
                            .toFloat(),
                        baseInsetPx = baseInsetPx(),
                    )
                },
            shape = RoundedCornerShape(EpisodeMiniVideoLayout.corner),
            color = stageBackground,
            shadowElevation = 6.dp,
        ) {
            Box(
                modifier = Modifier
                    .clickable(onClickLabel = openLabel) { onEvent(EpisodeMiniPlayerUiEvent.OnClick) }
                    .semantics { contentDescription = "${player.title}, ${player.seriesTitle}" },
            ) {
                EpisodeStagePicture(
                    scenes = player.scenes,
                    modifier = Modifier.matchParentSize(),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(controlScrim),
                )
                EpisodeMiniPlayPauseButton(
                    status = player.status,
                    onClick = { onEvent(EpisodeMiniPlayerUiEvent.OnPlayPauseClick) },
                )
                IconButton(
                    onClick = { onEvent(EpisodeMiniPlayerUiEvent.OnCloseClick) },
                    colors = IconButtonDefaults.iconButtonColors(contentColor = onStage),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(controlSize),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.episode_mini_player_stop),
                    )
                }
                player.progress?.let { progress ->
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(progressHeight),
                        color = stagePrimary,
                        trackColor = Color.White.copy(alpha = 0.3f),
                        strokeCap = StrokeCap.Butt,
                        gapSize = 0.dp,
                        drawStopIndicator = {},
                    )
                }
            }
        }
    }
}

@Composable
private fun BoxScope.EpisodeMiniPlayPauseButton(
    status: EpisodePlayerStatus,
    onClick: () -> Unit,
) {
    val modifier = Modifier
        .align(Alignment.TopStart)
        .size(controlSize)
    if (status == EpisodePlayerStatus.LOADING) {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = onStage,
                strokeWidth = 2.5.dp,
            )
        }
        return
    }
    val (icon, label) = status.toPlayPauseIcon()
    IconButton(
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(contentColor = onStage),
        modifier = modifier,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = stringResource(label),
        )
    }
}

private fun EpisodePlayerStatus.toPlayPauseIcon(): Pair<ImageVector, Int> = when (this) {
    EpisodePlayerStatus.PLAYING -> Icons.Rounded.Pause to R.string.episode_player_pause
    EpisodePlayerStatus.FAILED -> Icons.Rounded.Refresh to R.string.episode_player_retry
    EpisodePlayerStatus.ENDED -> Icons.Rounded.Replay to R.string.episode_mini_player_replay
    EpisodePlayerStatus.LOADING, EpisodePlayerStatus.PAUSED -> Icons.Rounded.PlayArrow to R.string.episode_player_play
}
