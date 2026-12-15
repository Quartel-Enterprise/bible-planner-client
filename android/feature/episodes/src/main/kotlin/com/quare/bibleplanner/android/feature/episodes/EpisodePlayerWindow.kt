package com.quare.bibleplanner.android.feature.episodes

import android.app.Activity
import android.content.pm.ActivityInfo
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/*
 * Why: the full screen button turns the phone on its side, as a video player does, and leaving it turns it back; the
 * screen gives the rotation back to the sensor once the player leaves, so no other screen stays locked.
 */
internal class PlayerOrientation(
    private val activity: Activity?,
) {
    private val playerOrientations = setOf(
        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE,
        ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT,
    )

    fun enterFullScreen() {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    }

    // Why: a phone held on its side would show full screen again, so leaving it turns the screen upright.
    fun exitFullScreen(isOnItsSide: Boolean) {
        activity?.requestedOrientation = if (isOnItsSide) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    /*
     * Why: turning the screen recreates the activity and disposes the player with it, which must keep the rotation it
     * asked for; only leaving the player gives it back, and only a rotation the player asked for.
     */
    fun release() {
        val safeActivity = activity ?: return
        if (safeActivity.isChangingConfigurations) return
        if (safeActivity.requestedOrientation in playerOrientations) {
            safeActivity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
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
        val controller = activity?.window?.let { window -> WindowCompat.getInsetsController(window, window.decorView) }
        val wasLight = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose {
            if (wasLight != null) controller.isAppearanceLightStatusBars = wasLight
        }
    }
}

/*
 * Why: full screen gives the whole screen to the stage; a swipe from an edge shows the bars for a moment. The window
 * reaches into the camera cutout too, or the cutout's side shows a band of the page's color beside the video; the
 * stage's controls keep clear of it on their own.
 */
@Composable
internal fun HiddenSystemBarsEffect() {
    val activity = LocalActivity.current
    DisposableEffect(activity) {
        val window = activity?.window
        val controller = window?.let { safeWindow ->
            WindowCompat.getInsetsController(safeWindow, safeWindow.decorView)
        }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        // Why: a cutout mode only exists from Android 9, and older phones have no cutout to reach into.
        val previousCutoutMode = window
            ?.takeIf { Build.VERSION.SDK_INT >= Build.VERSION_CODES.P }
            ?.attributes
            ?.layoutInDisplayCutoutMode
        if (previousCutoutMode != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            if (previousCutoutMode != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = previousCutoutMode }
            }
        }
    }
}
