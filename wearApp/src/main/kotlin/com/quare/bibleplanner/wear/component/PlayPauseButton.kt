package com.quare.bibleplanner.wear.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.FilledIconButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButtonDefaults
import androidx.wear.compose.material3.OutlinedIconButton
import androidx.wear.compose.material3.touchTargetAwareSize
import com.quare.bibleplanner.wear.R

// Why: Google's sizes for the play button of a player, below and above its limit for a large screen.
private val smallScreenRingSize = 60.dp
private val largeScreenRingSize = 72.dp
private val ringWidth = 4.dp

@Composable
internal fun PlayPauseButton(
    isPlaying: Boolean,
    style: PlayPauseStyle,
    onClick: () -> Unit,
) {
    val ringSize = if (isLargeScreen()) largeScreenRingSize else smallScreenRingSize
    val buttonModifier = Modifier.touchTargetAwareSize(
        if (isLargeScreen()) IconButtonDefaults.LargeButtonSize else IconButtonDefaults.SmallButtonSize,
    )
    val onTap = withTapHaptics(onClick)
    Box(
        modifier = Modifier.size(ringSize),
        contentAlignment = Alignment.Center,
    ) {
        when (style) {
            is PlayPauseStyle.WithProgress -> {
                // Why: the options already say the time to a screen reader.
                CircularProgressIndicator(
                    progress = { style.fraction },
                    modifier = Modifier.size(ringSize).clearAndSetSemantics {},
                    strokeWidth = ringWidth,
                )
                FilledIconButton(
                    onClick = onTap,
                    modifier = buttonModifier,
                ) {
                    PlayPauseIcon(isPlaying)
                }
            }

            PlayPauseStyle.Outlined -> OutlinedIconButton(
                onClick = onTap,
                modifier = buttonModifier,
            ) {
                PlayPauseIcon(isPlaying)
            }
        }
    }
}

@Composable
private fun PlayPauseIcon(isPlaying: Boolean) {
    Icon(
        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
        contentDescription = stringResource(
            if (isPlaying) R.string.wear_listening_pause else R.string.wear_listening_play,
        ),
    )
}
