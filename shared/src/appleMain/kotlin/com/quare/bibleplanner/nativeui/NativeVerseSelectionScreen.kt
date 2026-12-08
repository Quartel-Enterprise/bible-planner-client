package com.quare.bibleplanner.nativeui

// Why: the selection panel sits beside the reader on wide screens and over its bottom on narrow ones.
interface NativeVerseSelectionScreen :
    NativeScreen,
    NativeWideLayoutAware

/*
 * Why: on narrow screens the panel only covers the reader's bottom, so the reader above it keeps taking taps that
 * grow the selection; the root sizes the panel's view to the height, in points with the home indicator, that the
 * SwiftUI panel reports here.
 */
class NativeVerseSelectionHost internal constructor(
    private val onPanelHeightReported: (Double) -> Unit,
) {
    fun onPanelHeightChange(heightPoints: Double) {
        onPanelHeightReported(heightPoints)
    }
}
