package com.quare.bibleplanner.wear.episodes

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import coil3.compose.AsyncImagePainter
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchEpisodePlayerUiEvent
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchEpisodePlayerUiState
import com.quare.bibleplanner.wear.component.CoverImage
import com.quare.bibleplanner.wear.component.PlayPauseStyle
import com.quare.bibleplanner.wear.component.SecondaryText

private const val TITLE_MAX_LINES = 2
private const val TOP_SHADE_ALPHA = 0.5f
private const val CAPTIONED_COVER_ALPHA = 0.55f
private const val TEXT_PADDING_FRACTION = 0.1f
private const val BOTTOM_PADDING_FRACTION = 0.04f

/*
 * Why: fills the screen, with the text and the controls at the bottom, so a longer title grows over the cover instead of
 * pushing the controls off a round screen. The caption takes the title's place, as there is no room for both.
 */
@Composable
internal fun EpisodeCoverItem(
    state: WatchEpisodePlayerUiState.Player,
    coverPainter: AsyncImagePainter,
    isAmbient: Boolean,
    onEvent: (WatchEpisodePlayerUiEvent) -> Unit,
) {
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    val screenHeight = configuration.screenHeightDp.dp
    val isCaptionShown = state.isCaptionShown && !isAmbient
    // Why: wider than the list leaves its items, to reach both edges of the screen.
    Box(modifier = Modifier.requiredWidth(screenWidth)) {
        if (!isAmbient) {
            CoverImage(
                painter = coverPainter,
                alpha = if (isCaptionShown) CAPTIONED_COVER_ALPHA else 1f,
                topShadeAlpha = TOP_SHADE_ALPHA,
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .heightIn(min = screenHeight)
                .padding(bottom = screenHeight * BOTTOM_PADDING_FRACTION),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(
                space = 2.dp,
                alignment = Alignment.Bottom,
            ),
        ) {
            Box(modifier = Modifier.padding(horizontal = screenWidth * TEXT_PADDING_FRACTION)) {
                if (isCaptionShown) {
                    EpisodeCaptionText(state.caption)
                } else {
                    Text(
                        text = state.title,
                        textAlign = TextAlign.Center,
                        maxLines = TITLE_MAX_LINES,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
            EpisodePlaybackRow(
                isPlaying = state.isPlaying,
                playPauseStyle = if (isAmbient) {
                    PlayPauseStyle.Outlined
                } else {
                    PlayPauseStyle.WithProgress(state.calculateProgress())
                },
                onEvent = onEvent,
            )
            // Why: the always-on screen is redrawn once a minute, so its time would be wrong; its line stays taken.
            SecondaryText(text = if (isAmbient) "" else DateUtils.formatElapsedTime(state.positionSeconds))
        }
    }
}

private fun WatchEpisodePlayerUiState.Player.calculateProgress(): Float = if (durationSeconds > 0) {
    (positionSeconds.toFloat() / durationSeconds).coerceIn(0f, 1f)
} else {
    0f
}
