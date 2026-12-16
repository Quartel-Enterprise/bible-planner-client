package com.quare.bibleplanner.android.feature.episodes

// Why: the seconds a run of double taps on one side skipped, shown there until the taps stop; id restarts its timer.
internal data class StageSkipFeedback(
    val isForward: Boolean,
    val seconds: Int,
    val id: Int,
)
