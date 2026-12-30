package com.quare.bibleplanner.wear.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.LevelIndicator
import androidx.wear.compose.material3.ScreenScaffold
import com.quare.bibleplanner.wear.audio.WearVolume
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

private const val TEXT_PADDING_FRACTION = 0.13f
private val clockHeight = 26.dp
private val bottomPadding = 2.dp

/*
 * Why: one screen that never scrolls, with everything a player needs in reach. The controls keep their size, and the text
 * takes what is left between the clock and them, whatever the size of the letters.
 */
@Composable
internal fun PlayerScaffold(
    volume: WearVolume,
    background: @Composable BoxScope.() -> Unit,
    playback: @Composable () -> Unit,
    actions: @Composable () -> Unit,
    text: @Composable BoxScope.() -> Unit,
) {
    var turnCount by remember { mutableIntStateOf(0) }
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    VolumeCrownBox(
        volume = volume,
        onTurn = { turnCount++ },
    ) {
        ScreenScaffold {
            background()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = clockHeight * LocalDensity.current.fontScale,
                        bottom = bottomPadding,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = screenWidth * TEXT_PADDING_FRACTION),
                    contentAlignment = Alignment.Center,
                    content = text,
                )
                playback()
                actions()
            }
        }
        VolumeLevelIndicator(
            volume = volume,
            turnCount = turnCount,
        )
    }
}

// Why: only while the crown turns, as Google asks, since it takes the edge of the screen.
@Composable
private fun BoxScope.VolumeLevelIndicator(
    volume: WearVolume,
    turnCount: Int,
) {
    val visibleTime = 2.seconds
    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(turnCount) {
        if (turnCount == 0) return@LaunchedEffect
        isVisible = true
        delay(visibleTime)
        isVisible = false
    }
    AnimatedVisibility(
        visible = isVisible,
        modifier = Modifier.align(Alignment.CenterStart),
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        LevelIndicator(value = { volume.level })
    }
}
