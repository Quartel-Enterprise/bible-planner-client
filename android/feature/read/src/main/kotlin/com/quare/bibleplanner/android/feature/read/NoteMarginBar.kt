package com.quare.bibleplanner.android.feature.read

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.notedrawing.canvas.NoteCanvasGroupState
import com.quare.bibleplanner.android.notedrawing.canvas.NoteCanvasPill
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop

private const val BAR_STAY_MILLIS = 6_000L

// Why: the box stays when the bar goes, so whoever measures it learns that it takes no room anymore.
@Composable
internal fun NoteMarginBar(
    canvasGroup: NoteCanvasGroupState<*>,
    modifier: Modifier = Modifier,
) {
    var isPenInUse by remember { mutableStateOf(false) }
    val accessibilityManager = LocalAccessibilityManager.current
    LaunchedEffect(canvasGroup, accessibilityManager) {
        val stayMillis = accessibilityManager?.calculateRecommendedTimeoutMillis(
            originalTimeoutMillis = BAR_STAY_MILLIS,
            containsIcons = true,
            containsText = false,
            containsControls = true,
        ) ?: BAR_STAY_MILLIS
        snapshotFlow { canvasGroup.penUseCount }.drop(1).collectLatest {
            isPenInUse = true
            delay(stayMillis)
            isPenInUse = false
        }
    }
    Box(modifier = modifier) {
        AnimatedVisibility(
            visible = isPenInUse,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            NoteCanvasPill(
                modifier = Modifier.padding(16.dp),
                state = canvasGroup,
            )
        }
    }
}
