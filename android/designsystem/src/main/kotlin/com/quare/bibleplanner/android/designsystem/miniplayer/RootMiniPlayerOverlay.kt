package com.quare.bibleplanner.android.designsystem.miniplayer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.layout.LocalRootMiniPlayerState
import com.quare.bibleplanner.android.designsystem.layout.bottomPadding
import com.quare.bibleplanner.android.designsystem.layout.rememberNavigationBarBottomPx
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme

// Why: the gap under the root's card, which getMiniPlayerRowCenterYPx counts too.
internal val rootMiniPlayerBottomGap = 4.dp

/*
 * Why: what plays stays a tap away over every screen of the root: above the tab bar on the main screen, and under any
 * other screen, which is laid out above it. The card reports its height to RootMiniPlayerState, so what else sits at
 * the bottom (the tabs' lists and FABs, the snackbar, the study card, the screens on top) stays above it. The chapter's
 * and the episode's mini players share it; their ViewModels let at most one of them show.
 */
@Composable
fun <T : Any> RootMiniPlayerOverlay(
    player: T?,
    modifier: Modifier = Modifier,
    card: @Composable (player: T, modifier: Modifier) -> Unit,
) {
    val miniPlayerState = LocalRootMiniPlayerState.current
    val navigationBarBottomPx = rememberNavigationBarBottomPx()
    val reporter = remember { Any() }
    val lastPlayer = remember { LastShownPlayer<T>() }
    // Why: the session ends before the card slides out, and an emptied card would collapse while it leaves.
    val shownPlayer = player?.also { lastPlayer.player = it } ?: lastPlayer.player
    val isVisible = player != null
    var measuredHeightPx by remember { mutableIntStateOf(0) }
    // Why: read here, so a new measure recomposes; what it covers drops back as soon as it starts to leave.
    val shownHeightPx = if (isVisible) measuredHeightPx.toFloat() else 0f
    SideEffect {
        miniPlayerState.reportHeightPx(
            reporter = reporter,
            heightPx = shownHeightPx,
        )
    }
    DisposableEffect(miniPlayerState) {
        onDispose {
            miniPlayerState.reportHeightPx(
                reporter = reporter,
                heightPx = 0f,
            )
        }
    }
    ExpressiveTheme {
        Box(modifier = modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = isVisible,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .bottomPadding(heightPx = { miniPlayerState.getBaseInsetPx(navigationBarBottomPx()) }),
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            ) {
                shownPlayer?.let { shown ->
                    card(
                        shown,
                        Modifier
                            .onSizeChanged { size -> measuredHeightPx = size.height }
                            .padding(bottom = rootMiniPlayerBottomGap),
                    )
                }
            }
        }
    }
}

// Why: a plain holder, since the kept player only feeds the exit animation and must not trigger a composition.
private class LastShownPlayer<T : Any> {
    var player: T? = null
}
