package com.quare.bibleplanner.wear.component

import android.media.AudioManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.getSystemService
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.foundation.requestFocusOnHierarchyActive
import androidx.wear.compose.material3.LevelIndicator
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import com.quare.bibleplanner.wear.audio.WearVolume
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

// Why: the crown is the volume here, as in every player of Wear OS, so the options below scroll by touch.
@Composable
internal fun VolumePlayerScreen(
    isTopEdgeToEdge: Boolean,
    content: TransformingLazyColumnScope.(TransformationSpec) -> Unit,
) {
    // Why: a cover that fails to load gives its place to a shorter text, which the old position would leave off the top.
    val columnState = key(isTopEdgeToEdge) { rememberTransformingLazyColumnState() }
    val transformationSpec = rememberTransformationSpec()
    VolumeCrownItem {
        ScreenScaffold(scrollState = columnState) { contentPadding ->
            TransformingLazyColumn(
                state = columnState,
                contentPadding = if (isTopEdgeToEdge) contentPadding.withoutTop() else contentPadding,
                horizontalAlignment = Alignment.CenterHorizontally,
                rotaryScrollableBehavior = null,
                content = { content(transformationSpec) },
            )
        }
    }
}

@Composable
private fun VolumeCrownItem(content: @Composable () -> Unit) {
    val visibleTime = 2.seconds
    val context = LocalContext.current
    val volume = remember { WearVolume(checkNotNull(context.getSystemService<AudioManager>())) }
    var turnCount by remember { mutableIntStateOf(0) }
    var isLevelVisible by remember { mutableStateOf(false) }
    LaunchedEffect(turnCount) {
        if (turnCount == 0) return@LaunchedEffect
        isLevelVisible = true
        delay(visibleTime)
        isLevelVisible = false
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onRotaryScrollEvent { event ->
                volume.turn(event.verticalScrollPixels)
                turnCount++
                true
            }.requestFocusOnHierarchyActive()
            .focusable(),
    ) {
        content()
        AnimatedVisibility(
            visible = isLevelVisible,
            modifier = Modifier.align(Alignment.CenterStart),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            LevelIndicator(value = { volume.level })
        }
    }
}
