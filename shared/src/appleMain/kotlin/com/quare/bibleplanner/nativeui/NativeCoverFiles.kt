package com.quare.bibleplanner.nativeui

/*
 * Why: a FlowWatcher has no null to give Swift, so both files are null while there is no cover to draw, and the view goes
 * back to its icon. A series' cover has no grey one.
 */
data class NativeCoverFiles(
    val coloredJson: String?,
    val greyJson: String?,
)
