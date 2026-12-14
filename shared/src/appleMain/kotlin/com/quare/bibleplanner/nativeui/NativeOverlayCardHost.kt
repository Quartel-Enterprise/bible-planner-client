package com.quare.bibleplanner.nativeui

/*
 * Why: a SwiftUI card floating over the root must take only its own room, or its view would swallow the taps meant
 * for the screen below, and the root can't measure a hosted view's content. So the card tells the root here whether
 * it shows and how tall it is, and the root hosts its view at that height only while either says so (the height
 * outlives the visibility for the card's exit animation). The root hears each change through onChange.
 */
class NativeOverlayCardHost internal constructor(
    private val onChange: () -> Unit,
) {
    var isVisible: Boolean = false
        private set

    // Why: points, as UIKit and AppKit lay out.
    var heightPoints: Float = 0f
        private set

    val isHosted: Boolean
        get() = isVisible || heightPoints > 0f

    fun onVisibilityChange(isVisible: Boolean) {
        this.isVisible = isVisible
        onChange()
    }

    fun onHeightChange(heightPoints: Double) {
        this.heightPoints = heightPoints.toFloat()
        onChange()
    }
}
