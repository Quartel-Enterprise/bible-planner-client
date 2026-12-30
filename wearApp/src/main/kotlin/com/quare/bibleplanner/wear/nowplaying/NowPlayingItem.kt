package com.quare.bibleplanner.wear.nowplaying

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CompactButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.Text
import com.quare.bibleplanner.core.watch.domain.model.WatchNowPlayingModel
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.component.trimTapTarget

/*
 * Why: the page's first line is where a round watch is at its narrowest, so the title is cut at MAX_WIDTH_FRACTION of the
 * screen. clockGap is for the ends of the clock, which hang lower than its middle and whose shade would cut the button.
 */
private const val MAX_WIDTH_FRACTION = 0.64f
private val clockGap = 4.dp
private val height = 24.dp
private val iconSize = 14.dp
private val contentPadding = PaddingValues(horizontal = 8.dp)

/*
 * Why: takes the place of the page's first line instead of adding one, since on a small watch another line leaves the
 * button at the bottom no room for its text. Null with nothing playing, when the page keeps its own line.
 */
internal fun createNowPlayingItem(
    nowPlaying: WatchNowPlayingModel?,
    onClick: () -> Unit,
): (TransformingLazyColumnScope.() -> Unit)? = nowPlaying?.let { playing ->
    {
        item {
            NowPlayingButton(
                nowPlaying = playing,
                onClick = onClick,
            )
        }
    }
}

@Composable
private fun NowPlayingButton(
    nowPlaying: WatchNowPlayingModel,
    onClick: () -> Unit,
) {
    val maxWidth = LocalConfiguration.current.screenWidthDp.dp * MAX_WIDTH_FRACTION
    val openPlayerLabel = stringResource(R.string.wear_now_playing_open)
    CompactButton(
        onClick = onClick,
        modifier = Modifier
            .padding(top = clockGap)
            .widthIn(max = maxWidth)
            .trimTapTarget(height)
            .semantics {
                onClick(
                    label = openPlayerLabel,
                    action = null,
                )
            },
        icon = {
            Icon(
                imageVector = if (nowPlaying.isPlaying) Icons.Default.GraphicEq else Icons.Default.Pause,
                contentDescription = stringResource(
                    if (nowPlaying.isPlaying) R.string.wear_now_playing else R.string.wear_now_playing_paused,
                ),
                modifier = Modifier.size(iconSize),
            )
        },
        colors = ButtonDefaults.filledTonalButtonColors(),
        contentPadding = contentPadding,
    ) {
        Text(
            text = nowPlaying.title,
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
        )
    }
}
