package com.quare.bibleplanner.android.designsystem.transition

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

// Why: by default an element in flight is cut to the shared element it is in, and a cover leaves its card behind.
internal object UnclippedOverlay : SharedTransitionScope.OverlayClip {
    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState,
        bounds: Rect,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Path? = null
}
