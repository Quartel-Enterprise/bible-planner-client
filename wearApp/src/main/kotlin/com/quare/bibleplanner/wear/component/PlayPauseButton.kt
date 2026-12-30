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

private val ringSize = 60.dp
private val ringWidth = 3.dp

@Composable
internal fun PlayPauseButton(
    isPlaying: Boolean,
    style: PlayPauseStyle,
    onClick: () -> Unit,
) {
    when (style) {
        PlayPauseStyle.Filled -> FilledButton(
            isPlaying = isPlaying,
            onClick = onClick,
        )

        is PlayPauseStyle.WithProgress -> Box(
            modifier = Modifier.size(ringSize),
            contentAlignment = Alignment.Center,
        ) {
            // Why: a screen reader gets it from the line under the controls, with the time heard and the duration.
            CircularProgressIndicator(
                progress = { style.fraction },
                modifier = Modifier.size(ringSize).clearAndSetSemantics {},
                strokeWidth = ringWidth,
            )
            FilledButton(
                isPlaying = isPlaying,
                onClick = onClick,
            )
        }

        is PlayPauseStyle.Outlined -> Box(
            modifier = if (style.isRingPlaceKept) Modifier.size(ringSize) else Modifier,
            contentAlignment = Alignment.Center,
        ) {
            OutlinedIconButton(
                onClick = onClick,
                modifier = Modifier.touchTargetAwareSize(IconButtonDefaults.DefaultButtonSize),
            ) {
                PlayPauseIcon(isPlaying)
            }
        }
    }
}

@Composable
private fun FilledButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
) {
    FilledIconButton(
        onClick = onClick,
        modifier = Modifier.touchTargetAwareSize(IconButtonDefaults.DefaultButtonSize),
    ) {
        PlayPauseIcon(isPlaying)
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
