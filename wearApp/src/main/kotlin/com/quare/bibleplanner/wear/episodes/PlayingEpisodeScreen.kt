package com.quare.bibleplanner.wear.episodes

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.quare.bibleplanner.core.books.util.getBookName
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchEpisodePlayerUiEvent
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchEpisodePlayerUiState
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.component.CoverImage
import com.quare.bibleplanner.wear.component.PlayPauseStyle
import com.quare.bibleplanner.wear.component.PlayerActionsRow
import com.quare.bibleplanner.wear.component.PlayerOptionsDialog
import com.quare.bibleplanner.wear.component.PlayerScaffold
import com.quare.bibleplanner.wear.component.PlayerSoundDialog
import com.quare.bibleplanner.wear.component.SecondaryText
import com.quare.bibleplanner.wear.component.isAmbient
import com.quare.bibleplanner.wear.component.isLargeScreen
import com.quare.bibleplanner.wear.component.rememberCoverPainterOrNull
import com.quare.bibleplanner.wear.component.rememberWearVolume

private const val TITLE_MAX_LINES = 2
private const val TOP_SHADE_ALPHA = 0.5f
private const val COVER_ALPHA = 0.38f
private val textSpacing = 2.dp

@Composable
internal fun PlayingEpisodeScreen(
    state: WatchEpisodePlayerUiState.Player,
    onEvent: (WatchEpisodePlayerUiEvent) -> Unit,
) {
    val coverPainter = rememberCoverPainterOrNull(state.coverUrl)
    val isAmbient = isAmbient()
    val isLargeScreen = isLargeScreen()
    val volume = rememberWearVolume()
    var isSoundShown by rememberSaveable { mutableStateOf(false) }
    var areOptionsShown by rememberSaveable { mutableStateOf(false) }
    PlayerScaffold(
        volume = volume,
        background = {
            // Why: dark enough for the text to be read over a white picture (4.5:1).
            if (coverPainter != null && !isAmbient) {
                CoverImage(
                    painter = coverPainter,
                    alpha = COVER_ALPHA,
                    topShadeAlpha = TOP_SHADE_ALPHA,
                )
            }
        },
        playback = {
            EpisodePlaybackRow(
                isPlaying = state.isPlaying,
                playPauseStyle = if (isAmbient) {
                    PlayPauseStyle.Outlined
                } else {
                    PlayPauseStyle.WithProgress(state.calculateProgress())
                },
                onEvent = onEvent,
            )
        },
        actions = {
            PlayerActionsRow(
                outputDevice = state.outputDevice,
                isVisible = !isAmbient,
                nextIcon = Icons.Default.SkipNext,
                nextDescription = state.nextEpisode?.let { episode ->
                    stringResource(R.string.wear_episode_next, episode.title)
                },
                onSoundClick = { isSoundShown = true },
                onNextClick = { onEvent(WatchEpisodePlayerUiEvent.OnNextClick) },
                onMoreClick = { areOptionsShown = true },
            )
        },
    ) {
        EpisodeText(
            state = state,
            isCaptionShown = state.isCaptionShown && !isAmbient,
            hasCover = coverPainter != null,
        )
    }
    PlayerSoundDialog(
        isVisible = isSoundShown,
        volume = volume,
        outputDevice = state.outputDevice,
        onOutputClick = { onEvent(WatchEpisodePlayerUiEvent.OnOutputClick) },
        onDismiss = { isSoundShown = false },
    )
    PlayerOptionsDialog(
        isVisible = areOptionsShown,
        title = state.title,
        details = listOf(
            state.getPositionLabel(),
            stringResource(
                R.string.wear_episode_time,
                DateUtils.formatElapsedTime(state.positionSeconds),
                DateUtils.formatElapsedTime(state.durationSeconds),
            ),
        ),
        onDismiss = { areOptionsShown = false },
    ) { transformationSpec ->
        episodeOptions(
            state = state,
            isNextOffered = !isLargeScreen,
            transformationSpec = transformationSpec,
            onEvent = onEvent,
            onLeave = { areOptionsShown = false },
        )
    }
}

/*
 * Why: over a cover there is only the title, or the caption in its place, so the picture is still seen. Without one there are
 * two texts, if a small watch with large letters has room for both. The options say the title and which episode it is.
 */
@Composable
private fun EpisodeText(
    state: WatchEpisodePlayerUiState.Player,
    isCaptionShown: Boolean,
    hasCover: Boolean,
) {
    val typography = MaterialTheme.typography
    val neededHeight = with(LocalDensity.current) {
        if (isCaptionShown) {
            typography.titleMedium.lineHeight.toDp() + typography.bodySmall.lineHeight.toDp() * CAPTION_LINES
        } else {
            typography.bodySmall.lineHeight.toDp() + typography.titleMedium.lineHeight.toDp() * TITLE_MAX_LINES
        }
    } + textSpacing
    BoxWithConstraints(contentAlignment = Alignment.Center) {
        val hasRoomForBoth = !hasCover && maxHeight >= neededHeight
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(textSpacing),
        ) {
            if (!isCaptionShown && hasRoomForBoth) {
                SecondaryText(
                    text = state.getPositionLabel(),
                    maxLines = 1,
                )
            }
            if (!isCaptionShown || hasRoomForBoth) {
                Text(
                    text = state.title,
                    textAlign = TextAlign.Center,
                    maxLines = if (isCaptionShown) 1 else TITLE_MAX_LINES,
                    overflow = TextOverflow.Ellipsis,
                    style = typography.titleMedium,
                )
            }
            if (isCaptionShown) EpisodeCaptionText(state.caption)
        }
    }
}

@Composable
private fun WatchEpisodePlayerUiState.Player.getPositionLabel(): String {
    val bookName = bookId.getBookName()
    return episodeCount?.let { count ->
        stringResource(R.string.wear_episode_position, bookName, episodeNumber, count)
    } ?: stringResource(R.string.wear_episode_position_only, bookName, episodeNumber)
}

private fun WatchEpisodePlayerUiState.Player.calculateProgress(): Float = if (durationSeconds > 0) {
    (positionSeconds.toFloat() / durationSeconds).coerceIn(0f, 1f)
} else {
    0f
}
