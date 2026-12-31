package com.quare.bibleplanner.android.designsystem.transition

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun Modifier.sharedElementWithRelayout(
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    key: Any,
    zIndexInOverlay: Float = 0f,
): Modifier = with(sharedTransitionScope) {
    relayoutAfterSharedTransition(sharedTransitionScope)
        .sharedElement(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = animatedVisibilityScope,
            zIndexInOverlay = zIndexInOverlay,
        )
}
