package com.quare.bibleplanner.android.designsystem.pointer

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerId

/*
 * Why: a screen that opens a panel while the finger is still down moves to another scene, and Compose ends the gestures
 * of everything it moves. The root navigation, which stays in place, goes on telling the screen where the finger is.
 */
class HeldPointerState {
    private var pointerId: PointerId? = null
    private var onMove: ((positionInRoot: Offset) -> Unit)? = null

    // Why: until the finger lifts. The root takes its moves from then on, so nothing under it scrolls meanwhile.
    fun follow(
        pointerId: PointerId,
        onMove: (positionInRoot: Offset) -> Unit,
    ) {
        this.pointerId = pointerId
        this.onMove = onMove
    }

    internal fun isFollowing(pointerId: PointerId): Boolean = this.pointerId == pointerId

    internal fun move(positionInRoot: Offset) {
        onMove?.invoke(positionInRoot)
    }

    internal fun release() {
        pointerId = null
        onMove = null
    }
}
