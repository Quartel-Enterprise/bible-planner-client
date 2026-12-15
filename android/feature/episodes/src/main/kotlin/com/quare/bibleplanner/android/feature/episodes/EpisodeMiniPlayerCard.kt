package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.quare.bibleplanner.android.designsystem.date.toClockText
import com.quare.bibleplanner.android.designsystem.miniplayer.MiniPlayerCard
import com.quare.bibleplanner.android.designsystem.miniplayer.MiniPlayerCloseButton
import com.quare.bibleplanner.android.designsystem.miniplayer.MiniPlayerTitleColumn
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeArtworkUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import kotlin.time.Duration.Companion.seconds

// Why: the watch page's stage lands on it when the page shrinks into the mini player.
internal val episodeMiniPlayerArtworkSize = 44.dp
private val playSize = 40.dp
private val artworkShape = RoundedCornerShape(10.dp)

// Why: the chapter's mini player's card, with the episode's first scene where it shows its play button.
@Composable
internal fun EpisodeMiniPlayerCard(
    player: EpisodeMiniPlayerUiModel,
    onEvent: (EpisodeMiniPlayerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    MiniPlayerCard(
        progress = player.progress,
        modifier = modifier,
    ) {
        EpisodeMiniPlayerArtworkImage(
            artwork = player.artwork,
            onClick = { onEvent(EpisodeMiniPlayerUiEvent.OnClick) },
        )
        MiniPlayerTitleColumn(
            title = player.title,
            subtitle = episodeMiniPlayerSubtitle(player),
            isAnimating = player.status
                .takeIf { it == EpisodePlayerStatus.PLAYING || it == EpisodePlayerStatus.PAUSED }
                ?.let { it == EpisodePlayerStatus.PLAYING },
            onClick = { onEvent(EpisodeMiniPlayerUiEvent.OnClick) },
        )
        EpisodePlayPauseButton(
            status = player.status,
            onClick = { onEvent(EpisodeMiniPlayerUiEvent.OnPlayPauseClick) },
        )
        if (player.status == EpisodePlayerStatus.PLAYING || player.status == EpisodePlayerStatus.PAUSED) {
            IconButton(onClick = { onEvent(EpisodeMiniPlayerUiEvent.OnSkipForwardClick) }) {
                Icon(
                    imageVector = Icons.Rounded.FastForward,
                    contentDescription = stringResource(R.string.episode_player_skip_forward),
                )
            }
        }
        MiniPlayerCloseButton(
            contentDescription = stringResource(R.string.episode_mini_player_stop),
            onClick = { onEvent(EpisodeMiniPlayerUiEvent.OnCloseClick) },
        )
    }
}

@Composable
private fun episodeMiniPlayerSubtitle(player: EpisodeMiniPlayerUiModel): String = when (player.status) {
    EpisodePlayerStatus.LOADING -> stringResource(R.string.episode_player_loading)

    EpisodePlayerStatus.FAILED -> stringResource(R.string.episode_player_failed_title)

    EpisodePlayerStatus.ENDED -> stringResource(R.string.episode_player_finished)

    EpisodePlayerStatus.PLAYING, EpisodePlayerStatus.PAUSED -> stringResource(
        R.string.episode_mini_player_subtitle,
        player.seriesTitle,
        player.remainingSeconds.seconds.toClockText(),
    )
}

// Why: decorative, as the title beside it names the episode; it opens the player as the titles do.
@Composable
private fun EpisodeMiniPlayerArtworkImage(
    artwork: EpisodeArtworkUiModel?,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val baseInsetPx = rememberMiniPlayerBaseInsetPx()
    Box(
        modifier = Modifier
            .onGloballyPositioned { coordinates ->
                EpisodeMiniPlayerArtworkBounds.report(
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
            }.size(episodeMiniPlayerArtworkSize)
            .clip(artworkShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(onClick = onClick)
            .clearAndSetSemantics {},
    ) {
        artwork?.let { shown ->
            val request = remember(shown.imageUrl) {
                ImageRequest
                    .Builder(context)
                    .data(shown.imageUrl)
                    .memoryCacheKey(shown.cacheKey)
                    .diskCacheKey(shown.cacheKey)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(episodeMiniPlayerArtworkSize),
            )
        }
    }
}

@Composable
private fun RowScope.EpisodePlayPauseButton(
    status: EpisodePlayerStatus,
    onClick: () -> Unit,
) {
    if (status == EpisodePlayerStatus.LOADING) {
        Box(
            modifier = Modifier.size(playSize),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.5.dp,
            )
        }
        return
    }
    val (icon, label) = status.toPlayPauseIcon()
    FilledTonalIconButton(
        modifier = Modifier.size(playSize),
        onClick = onClick,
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
