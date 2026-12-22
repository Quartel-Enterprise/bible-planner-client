package com.quare.bibleplanner.android.feature.episodes

// Why: the seconds a run of double taps or keys to one side skipped, shown there until they stop; id restarts its timer.
internal data class StageSkipFeedback(
    val isForward: Boolean,
    val seconds: Int,
    val id: Int,
)
