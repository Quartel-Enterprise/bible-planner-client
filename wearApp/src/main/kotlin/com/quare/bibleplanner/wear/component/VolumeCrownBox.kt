package com.quare.bibleplanner.wear.component

import android.media.AudioManager
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.core.content.getSystemService
import androidx.wear.compose.foundation.requestFocusOnHierarchyActive
import com.quare.bibleplanner.wear.audio.WearVolume

@Composable
internal fun rememberWearVolume(): WearVolume {
    val context = LocalContext.current
    return remember { WearVolume(checkNotNull(context.getSystemService<AudioManager>())) }
}

// Why: the crown is the volume in every player of Wear OS, so nothing inside may take it to scroll.
@Composable
internal fun VolumeCrownBox(
    volume: WearVolume,
    onTurn: () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onRotaryScrollEvent { event ->
                volume.turn(
                    pixels = event.verticalScrollPixels,
                    onLimitReached = {
                        haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                    },
                )
                onTurn()
                true
            }.requestFocusOnHierarchyActive()
            .focusable(),
        content = content,
    )
}
