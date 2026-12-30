package com.quare.bibleplanner.wear.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButton
import androidx.wear.compose.material3.IconButtonDefaults
import androidx.wear.compose.material3.touchTargetAwareSize

@Composable
internal fun PlaybackRowItem(
    isPlaying: Boolean,
    playPauseStyle: PlayPauseStyle,
    backwardIcon: ImageVector,
    backwardDescription: String,
    forwardIcon: ImageVector,
    forwardDescription: String,
    onBackwardClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onForwardClick: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepButton(
            icon = backwardIcon,
            description = backwardDescription,
            onClick = onBackwardClick,
        )
        PlayPauseButton(
            isPlaying = isPlaying,
            style = playPauseStyle,
            onClick = onPlayPauseClick,
        )
        StepButton(
            icon = forwardIcon,
            description = forwardDescription,
            onClick = onForwardClick,
        )
    }
}

// Why: with no background, which would weigh as much as the play button and hide more of a cover.
@Composable
private fun StepButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = withTapHaptics(onClick),
        modifier = Modifier.touchTargetAwareSize(IconButtonDefaults.SmallButtonSize),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
        )
    }
}
