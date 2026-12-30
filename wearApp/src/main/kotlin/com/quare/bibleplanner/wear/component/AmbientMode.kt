package com.quare.bibleplanner.wear.component

import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.wear.compose.foundation.AmbientMode
import androidx.wear.compose.foundation.LocalAmbientModeManager
import androidx.wear.compose.foundation.rememberAmbientModeManager

/*
 * Why: one for the whole app, since a new one starts as if the screen were in use, and the next episode may open its player
 * with the wrist down. From Wear OS 6 on, the system keeps an app on the always-on screen by itself. Before it, the app
 * leaves the screen when the wrist goes down, and asking for the ambient mode there would keep it on.
 */
@Composable
internal fun AmbientModeRoot(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalAmbientModeManager provides if (hasAutomaticAlwaysOn()) rememberAmbientModeManager() else null,
        content = content,
    )
}

@Composable
internal fun isAmbient(): Boolean = LocalAmbientModeManager.current?.currentAmbientMode is AmbientMode.Ambient

@ChecksSdkIntAtLeast(api = Build.VERSION_CODES.BAKLAVA)
private fun hasAutomaticAlwaysOn(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA
