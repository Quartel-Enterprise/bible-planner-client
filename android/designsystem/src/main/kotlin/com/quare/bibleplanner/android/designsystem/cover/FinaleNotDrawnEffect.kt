package com.quare.bibleplanner.android.designsystem.cover

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

/*
 * Why: closing the screen would count the finale it plays as seen. By the state and not as the reading fails, since the
 * cover may have failed long before its finale was asked for.
 */
@Composable
fun FinaleNotDrawnEffect(
    isNotDrawn: Boolean,
    onCoverFail: () -> Unit,
) {
    val currentOnCoverFail by rememberUpdatedState(onCoverFail)
    LaunchedEffect(isNotDrawn) {
        if (isNotDrawn) currentOnCoverFail()
    }
}
