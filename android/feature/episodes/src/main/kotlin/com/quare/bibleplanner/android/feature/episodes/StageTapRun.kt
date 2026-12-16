package com.quare.bibleplanner.android.feature.episodes

// Why: the side third and time of the last tap on the stage, which a quick tap on the same side turns into a skip.
internal data class StageTapRun(
    val isForward: Boolean,
    val lastUptimeMillis: Long,
)
