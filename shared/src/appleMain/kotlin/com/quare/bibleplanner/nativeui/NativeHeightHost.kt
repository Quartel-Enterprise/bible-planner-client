package com.quare.bibleplanner.nativeui

/*
 * Why: the root lays out around heights only a SwiftUI screen can measure (the reader's bottom bar, the chat's
 * composer, the narrow verse selection panel), so the screen reports each one here, in points, and the root hears
 * every change.
 */
class NativeHeightHost internal constructor(
    private val onHeightReported: (Double) -> Unit,
) {
    fun onHeightChange(heightPoints: Double) {
        onHeightReported(heightPoints)
    }
}
