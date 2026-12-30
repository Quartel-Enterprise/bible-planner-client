package com.quare.bibleplanner.wear.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

// Why: the players are used without looking, so a light tap on the wrist says that the button was hit.
@Composable
internal fun withTapHaptics(onClick: () -> Unit): () -> Unit {
    val haptics = LocalHapticFeedback.current
    return {
        haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
        onClick()
    }
}
