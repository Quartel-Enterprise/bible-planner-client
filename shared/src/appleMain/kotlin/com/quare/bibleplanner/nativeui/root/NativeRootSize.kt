package com.quare.bibleplanner.nativeui.root

// Why: both change in one step, so no state in between draws the day as a page that a dialog replaces at once.
internal data class NativeRootSize(
    val isWide: Boolean,
    val fitsWideDialog: Boolean,
)
