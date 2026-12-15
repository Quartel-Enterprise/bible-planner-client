package com.quare.bibleplanner.android.feature.episodes

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.core.view.WindowCompat

/*
 * Why: the full screen button turns the phone on its side, as a video player does, and leaving it turns it back; the
 * screen gives the rotation back to the sensor once the player leaves, so no other screen stays locked.
 */
internal class PlayerOrientation(
    private val activity: Activity?,
) {
    var hasRequested: Boolean = false
        private set

    fun enterFullScreen() {
        request(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE)
    }

    // Why: a phone held on its side would show full screen again, so leaving it turns the screen upright.
    fun exitFullScreen(isOnItsSide: Boolean) {
        request(
            if (isOnItsSide) ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
        )
    }

    fun release() {
        if (hasRequested) activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }

    private fun request(orientation: Int) {
        val safeActivity = activity ?: return
        hasRequested = true
        safeActivity.requestedOrientation = orientation
    }
}

@Composable
internal fun rememberPlayerOrientation(): PlayerOrientation {
    val activity = LocalActivity.current
    val orientation = remember(activity) { PlayerOrientation(activity) }
    DisposableEffect(orientation) {
        onDispose { orientation.release() }
    }
    return orientation
}

// Why: the stage's black strip sits under the status bar, so its icons turn light while the player shows.
@Composable
internal fun LightStatusBarIconsEffect() {
    val activity = LocalActivity.current
    DisposableEffect(activity) {
        val window = activity?.window
        val controller = window?.let { safeWindow -> WindowCompat.getInsetsController(safeWindow, safeWindow.decorView) }
        val wasLight = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose {
            if (wasLight != null) controller.isAppearanceLightStatusBars = wasLight
        }
    }
}
