package com.quare.bibleplanner.wear.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.FilledIconButton
import androidx.wear.compose.material3.FilledTonalIconButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButtonDefaults
import androidx.wear.compose.material3.touchTargetAwareSize
import com.quare.bibleplanner.wear.R

@Composable
internal fun PlaybackRowItem(
    isPlaying: Boolean,
    backwardIcon: ImageVector,
    backwardDescription: String,
    forwardIcon: ImageVector,
    forwardDescription: String,
    onBackwardClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onForwardClick: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepButton(
            icon = backwardIcon,
            description = backwardDescription,
            onClick = onBackwardClick,
        )
        FilledIconButton(
            onClick = onPlayPauseClick,
            modifier = Modifier.touchTargetAwareSize(IconButtonDefaults.DefaultButtonSize),
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = stringResource(
                    if (isPlaying) R.string.wear_listening_pause else R.string.wear_listening_play,
                ),
            )
        }
        StepButton(
            icon = forwardIcon,
            description = forwardDescription,
            onClick = onForwardClick,
        )
    }
}

@Composable
private fun StepButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = Modifier.touchTargetAwareSize(IconButtonDefaults.SmallButtonSize),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
        )
    }
}
