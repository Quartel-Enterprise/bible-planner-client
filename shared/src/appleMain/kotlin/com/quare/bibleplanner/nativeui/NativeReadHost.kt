package com.quare.bibleplanner.nativeui

/*
 * Why: the root snackbars stay above the SwiftUI reader's bottom bar, which only the screen can measure, so it reports
 * the bar's height here, in points (zero while vertical reading hides the bar), and the root hears each change.
 */
class NativeReadHost internal constructor(
    private val onBottomBarHeightReported: (Double) -> Unit,
) {
    fun onBottomBarHeightChange(heightPoints: Double) {
        onBottomBarHeightReported(heightPoints)
    }
}
