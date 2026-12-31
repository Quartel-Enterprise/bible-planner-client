package com.quare.bibleplanner.android.designsystem.cover

enum class CoverSegment(
    internal val markerName: String,
) {
    // Why: a book not finished, or finished with its finale still to be seen, and every series.
    LOOP(markerName = "loop"),

    // Why: the finale's moment: the color reaches the top, the loop runs to its end, the finale plays once and FINISHED follows.
    FINALE(markerName = "finale"),

    FINISHED(markerName = "finished"),
}
