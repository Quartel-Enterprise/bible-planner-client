package com.quare.bibleplanner.android.designsystem.connection

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

// Why: what already tells the failure on screen hides the root's notice, which would say the same twice.
@Composable
fun ConnectionFailureShownEffect() {
    val actions = LocalConnectionActions.current
    DisposableEffect(actions) {
        actions?.onFailureShown()
        onDispose { actions?.onFailureHidden() }
    }
}
