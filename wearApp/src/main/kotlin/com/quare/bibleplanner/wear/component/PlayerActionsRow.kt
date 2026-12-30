package com.quare.bibleplanner.wear.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.FilledTonalIconButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.touchTargetAwareSize
import com.quare.bibleplanner.core.watch.domain.model.WatchAudioDeviceModel
import com.quare.bibleplanner.wear.R

private val buttonSize = 36.dp
private val iconSize = 20.dp
private val rowHeight = 48.dp
private val middleButtonDrop = 8.dp

/*
 * Why: the row follows the bottom of a round screen, so the button in the middle goes lower. A small watch has room for two,
 * and its next one is the first of the options.
 */
@Composable
internal fun PlayerActionsRow(
    outputDevice: WatchAudioDeviceModel?,
    isVisible: Boolean,
    nextIcon: ImageVector,
    nextDescription: String?,
    onSoundClick: () -> Unit,
    onNextClick: () -> Unit,
    onMoreClick: () -> Unit,
) {
    val isNextShown = nextDescription != null && isLargeScreen()
    val height = if (isLargeScreen()) rowHeight + middleButtonDrop else rowHeight
    Row(
        modifier = Modifier.height(height),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.Top,
    ) {
        // Why: gone from the always-on screen, but with their place kept, so nothing moves when the wrist comes up.
        if (!isVisible) return@Row
        ActionButton(
            icon = outputDevice.toIcon(),
            description = stringResource(R.string.wear_player_sound),
            onClick = onSoundClick,
        )
        if (isNextShown) {
            Box(modifier = Modifier.padding(top = middleButtonDrop)) {
                ActionButton(
                    icon = nextIcon,
                    description = nextDescription.orEmpty(),
                    onClick = onNextClick,
                )
            }
        }
        ActionButton(
            icon = Icons.Default.MoreHoriz,
            description = stringResource(R.string.wear_player_more),
            onClick = onMoreClick,
        )
    }
}

internal fun WatchAudioDeviceModel?.toIcon(): ImageVector =
    if (this == null || isWatchSpeaker) Icons.AutoMirrored.Filled.VolumeUp else Icons.Default.Headphones

@Composable
private fun ActionButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    FilledTonalIconButton(
        onClick = withTapHaptics(onClick),
        modifier = Modifier.touchTargetAwareSize(buttonSize),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            modifier = Modifier.size(iconSize),
        )
    }
}
