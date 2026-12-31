package com.quare.bibleplanner.android.designsystem.transition

import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.SharedTransitionScope.ResizeMode.Companion.RemeasureToBounds
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

private const val GROWTH_MILLIS = 460
private const val CROSSFADE_MILLIS = 200
private const val CONTROLS_DELAY_MILLIS = 200
private const val CONTROLS_Z_INDEX = 1f

// Why: a shared element inside those controls has its own place over the cover, and must not go under their ground.
const val SHARED_COVER_CONTROL_Z_INDEX: Float = 2f

private val coverBoundsTransform = BoundsTransform { _, _ ->
    tween(
        durationMillis = GROWTH_MILLIS,
        easing = EaseOutCubic,
    )
}

/*
 * Why: the upright cover of the list grows into the wide one of the book's page and goes back. They are two drawings, so
 * each is measured to the box in flight and cut to it, never stretched, and the one arriving fades in over the other,
 * which stays whole under it until the end: fading both would show the page through them. The relayout is for the page's
 * cover, which nothing else places again when a transition ends early (CMP-10888).
 */
@Composable
fun Modifier.sharedCoverBoundsOf(
    transitionScopes: TransitionScopes?,
    bookIdName: String,
): Modifier = if (transitionScopes == null) {
    this
} else {
    with(transitionScopes.sharedTransitionScope) {
        this@sharedCoverBoundsOf
            .relayoutAfterSharedTransition(transitionScopes.sharedTransitionScope)
            .sharedBounds(
                sharedContentState = rememberSharedContentState(key = "cover-$bookIdName"),
                animatedVisibilityScope = transitionScopes.animatedVisibilityScope,
                enter = fadeIn(tween(CROSSFADE_MILLIS)),
                exit = fadeOut(
                    tween(
                        durationMillis = 1,
                        delayMillis = GROWTH_MILLIS,
                    ),
                ),
                boundsTransform = coverBoundsTransform,
                resizeMode = RemeasureToBounds,
                clipInOverlayDuringTransition = UnclippedOverlay,
            )
    }
}

// Why: a cover in flight is drawn over everything, and with it over the buttons that float on it once it has landed.
@Composable
fun Modifier.overSharedCoverOf(transitionScopes: TransitionScopes?): Modifier = if (transitionScopes == null) {
    this
} else {
    with(transitionScopes) {
        val overlayModifier = with(sharedTransitionScope) {
            this@overSharedCoverOf.renderInSharedTransitionScopeOverlay(zIndexInOverlay = CONTROLS_Z_INDEX)
        }
        with(animatedVisibilityScope) {
            overlayModifier.animateEnterExit(
                enter = fadeIn(
                    tween(
                        durationMillis = CROSSFADE_MILLIS,
                        delayMillis = CONTROLS_DELAY_MILLIS,
                    ),
                ),
                exit = fadeOut(tween(CROSSFADE_MILLIS)),
            )
        }
    }
}
