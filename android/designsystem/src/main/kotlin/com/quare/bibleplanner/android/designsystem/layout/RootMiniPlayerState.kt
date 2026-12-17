package com.quare.bibleplanner.android.designsystem.layout

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp

/*
 * Why: the root's mini player stays over every screen while a chapter plays. On the main screen it floats right above
 * the tab bar, whose visible top the main screen hands over here, and the tabs pad their lists and lift their FABs by
 * its height. Any other screen is laid out above it instead (isPushingContent), so the screen's own bottom bar, FAB or
 * buttons stay clear of it without each screen knowing about it.
 */
class RootMiniPlayerState {
    // Why: the chapter's and the episode's mini players each report their own; at most one shows at a time.
    private val reportedHeightsPx = mutableStateMapOf<Any, Float>()

    // Why: zero while every mini player is hidden.
    val heightPx: Float
        get() = reportedHeightsPx.values.maxOrNull() ?: 0f

    internal var tabBarClearancePx: (() -> Float)? by mutableStateOf(null)

    // Why: the main screen's rail on a wide window, which the episode's video keeps clear of when moved to its side.
    internal var railWidthPx: (() -> Float)? by mutableStateOf(null)

    fun reportHeightPx(
        reporter: Any,
        heightPx: Float,
    ) {
        if (heightPx > 0f) reportedHeightsPx[reporter] = heightPx else reportedHeightsPx.remove(reporter)
    }

    val isPushingContent: Boolean
        get() = heightPx > 0f && tabBarClearancePx == null

    // Why: where the mini player rests: on the main screen's bar, or on the gesture bar under any other screen.
    fun getBaseInsetPx(navigationBarBottomPx: Float): Float = tabBarClearancePx?.invoke() ?: navigationBarBottomPx

    // Why: how much of the root's start side the main screen's rail takes, zero without one.
    fun getStartClearancePx(): Float = railWidthPx?.invoke() ?: 0f

    /*
     * Why: where the snackbar and the cards over the screens go. A screen laid out above the mini player reserves its
     * bar from its own bottom edge, which now sits on the mini player.
     */
    fun getOverlaysBottomPx(
        navigationBarBottomPx: Float,
        reservedPx: Float,
    ): Float {
        val screenInsetPx = maxOf(navigationBarBottomPx, reservedPx)
        return when {
            heightPx <= 0f -> screenInsetPx
            isPushingContent -> navigationBarBottomPx + heightPx + reservedPx
            else -> maxOf(screenInsetPx, getBaseInsetPx(navigationBarBottomPx) + heightPx)
        }
    }
}

val LocalRootMiniPlayerState = staticCompositionLocalOf { RootMiniPlayerState() }

// Why: the room a tab of the main screen keeps clear for the mini player at the end of its list.
@Composable
fun rememberRootMiniPlayerHeight(): Dp = with(LocalDensity.current) {
    LocalRootMiniPlayerState.current.heightPx.toDp()
}

// Why: the main screen hands over its bar's visible top while it shows; once a page covers it, the page goes above.
@Composable
fun ProvideTabBarClearanceToMiniPlayerEffect(clearancePx: () -> Float) {
    val state = LocalRootMiniPlayerState.current
    val currentClearancePx by rememberUpdatedState(clearancePx)
    DisposableEffect(state) {
        val provided: () -> Float = { currentClearancePx() }
        state.tabBarClearancePx = provided
        onDispose {
            if (state.tabBarClearancePx === provided) state.tabBarClearancePx = null
        }
    }
}

// Why: the main screen hands over its rail's width while it shows, so a video moved to its side stays beside it.
@Composable
fun ProvideRailClearanceToMiniPlayerEffect(widthPx: () -> Float) {
    val state = LocalRootMiniPlayerState.current
    val currentWidthPx by rememberUpdatedState(widthPx)
    DisposableEffect(state) {
        val provided: () -> Float = { currentWidthPx() }
        state.railWidthPx = provided
        onDispose {
            if (state.railWidthPx === provided) state.railWidthPx = null
        }
    }
}

/*
 * Why: a screen other than the main one is laid out above the mini player, so its own bottom bar, FAB or buttons stay
 * clear of it. Each screen keeps its own room while it slides in or out, so nothing jumps at the end of a transition. The gesture bar is under the mini player, so the screen no longer pads for it. The mini player's room
 * counts as consumed too, so a screen's imePadding doesn't leave that gap again between the keyboard and its field.
 */
@Composable
fun Modifier.aboveRootMiniPlayer(): Modifier {
    val state = LocalRootMiniPlayerState.current
    if (state.heightPx <= 0f) return this
    val height = with(LocalDensity.current) { state.heightPx.toDp() }
    val miniPlayerPadding = PaddingValues(bottom = height)
    return windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
        .padding(miniPlayerPadding)
        .consumeWindowInsets(miniPlayerPadding)
}
