package com.quare.bibleplanner.android.designsystem.player

// Why: the seconds the keys skipped in a row, back when negative; id restarts the time it stays on screen.
data class SkipRun(
    val seconds: Int,
    val id: Int,
)
