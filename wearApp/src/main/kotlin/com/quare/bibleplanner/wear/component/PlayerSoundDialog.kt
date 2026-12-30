package com.quare.bibleplanner.wear.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.wear.compose.material3.Dialog
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.Stepper
import androidx.wear.compose.material3.StepperLevelIndicator
import androidx.wear.compose.material3.Text
import com.quare.bibleplanner.core.watch.domain.model.WatchAudioDeviceModel
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.audio.WearVolume

private val outputButtonPadding = 24.dp

// Why: for who doesn't know that the crown is the volume, and the only place that says where the sound comes out.
@Composable
internal fun PlayerSoundDialog(
    isVisible: Boolean,
    volume: WearVolume,
    outputDevice: WatchAudioDeviceModel?,
    onOutputClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        visible = isVisible,
        onDismissRequest = onDismiss,
    ) {
        // Why: each output has a volume of its own, and the system's list of outputs, over this one, changes both.
        LaunchedEffect(volume, outputDevice) { volume.refresh() }
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { volume.refresh() }
        VolumeCrownBox(
            volume = volume,
            onTurn = {},
        ) {
            Stepper(
                value = volume.step,
                onValueChange = { step -> if (step > volume.step) volume.raise() else volume.lower() },
                valueProgression = 0..volume.lastStep,
                increaseIcon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = stringResource(R.string.wear_player_volume_up),
                    )
                },
                decreaseIcon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeDown,
                        contentDescription = stringResource(R.string.wear_player_volume_down),
                    )
                },
            ) {
                FilledTonalButton(
                    onClick = withTapHaptics(onOutputClick),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = outputButtonPadding),
                    icon = {
                        Icon(
                            imageVector = outputDevice.toIcon(),
                            contentDescription = null,
                        )
                    },
                    secondaryLabel = outputDevice?.let { device ->
                        {
                            Text(
                                // Why: the system calls the watch's own speaker a phone.
                                text = if (device.isWatchSpeaker) {
                                    stringResource(R.string.wear_player_this_watch)
                                } else {
                                    device.name
                                },
                                overflow = TextOverflow.Ellipsis,
                                maxLines = 1,
                            )
                        }
                    },
                ) {
                    Text(
                        text = stringResource(R.string.wear_player_output),
                        overflow = TextOverflow.Ellipsis,
                        maxLines = 1,
                    )
                }
            }
            StepperLevelIndicator(
                value = { volume.step },
                valueProgression = 0..volume.lastStep,
                modifier = Modifier.align(Alignment.CenterStart),
            )
        }
    }
}
