package com.quare.bibleplanner.android.feature.episodes

import android.app.Activity
import android.content.pm.ActivityInfo
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.quare.bibleplanner.android.designsystem.theme.isDark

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
     * Why: a configuration change the activity doesn't handle (a theme change) recreates it and disposes the
     * player with it, which must keep the rotation it asked for; only leaving the player gives it back, and only a
     * rotation the player asked for.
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

/*
 * Why: the stage's black strip sits under the status bar, so its icons turn light while the player shows. The root
 * sets them from the theme in a side effect of its own, after every recreation (a theme change) too, so the player
 * sets them in a side effect as well, which runs after the root's. Leaving gives back what the theme asks for, not what
 * the window had: right after a recreation the root hasn't set its own yet.
 */
@Composable
internal fun LightStatusBarIconsEffect() {
    val activity = LocalActivity.current
    val controller = remember(activity) {
        activity?.window?.let { window -> WindowCompat.getInsetsController(window, window.decorView) }
    }
    val isThemeLight by rememberUpdatedState(!MaterialTheme.colorScheme.isDark())
    SideEffect { controller?.isAppearanceLightStatusBars = false }
    DisposableEffect(controller) {
        onDispose { controller?.isAppearanceLightStatusBars = isThemeLight }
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
        val previousBehavior = controller?.systemBarsBehavior
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        // Why: a cutout mode only exists from Android 9, and older phones have no cutout to reach into.
        val previousCutoutMode = if (window != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val previousMode = window.attributes.layoutInDisplayCutoutMode
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            previousMode
        } else {
            null
        }
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            previousBehavior?.let { behavior -> controller?.systemBarsBehavior = behavior }
            if (window != null && previousCutoutMode != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = previousCutoutMode }
            }
        }
    }
}
