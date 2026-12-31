package com.quare.bibleplanner.android.designsystem.statusbar

import androidx.activity.compose.LocalActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.core.view.WindowCompat
import com.quare.bibleplanner.android.designsystem.theme.isDark

/*
 * Why: for a screen with something dark under the status bar in both themes, such as the episode player's stage. The
 * root sets the icons from the theme in a side effect of its own, after every recreation (a theme change) too, so this
 * sets them in a side effect as well, which runs after the root's. Leaving gives back what the theme asks for, not what
 * the window had: right after a recreation the root hasn't set its own yet.
 */
@Composable
fun LightStatusBarIconsEffect() {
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
