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
    // Why: at the bottom of a round screen, where the rows with a progress ring are, the edge would cut their background.
    val hasStepBackground = playPauseStyle == PlayPauseStyle.Filled
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepButton(
            icon = backwardIcon,
            description = backwardDescription,
            hasBackground = hasStepBackground,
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
            hasBackground = hasStepBackground,
            onClick = onForwardClick,
        )
    }
}

@Composable
private fun StepButton(
    icon: ImageVector,
    description: String,
    hasBackground: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.touchTargetAwareSize(IconButtonDefaults.SmallButtonSize),
        colors = if (hasBackground) {
            IconButtonDefaults.filledTonalIconButtonColors()
        } else {
            IconButtonDefaults.iconButtonColors()
        },
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
        )
    }
}
