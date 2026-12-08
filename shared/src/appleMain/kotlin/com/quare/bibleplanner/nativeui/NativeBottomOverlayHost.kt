package com.quare.bibleplanner.nativeui

/*
 * Why: the root snackbars stay above a bar at the bottom of a SwiftUI screen, which only the screen can measure, so
 * the screen reports its height here, in points from the window's bottom edge, and the root hears each change.
 */
class NativeBottomOverlayHost internal constructor(
    private val onHeightReported: (Double) -> Unit,
) {
    fun onHeightChange(heightPoints: Double) {
        onHeightReported(heightPoints)
    }
}
