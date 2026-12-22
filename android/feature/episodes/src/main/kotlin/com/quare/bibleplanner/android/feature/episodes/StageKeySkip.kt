package com.quare.bibleplanner.android.feature.episodes

// Why: the last skip a key made, back when negative, which the stage shows as it shows a double tap's.
internal data class StageKeySkip(
    val seconds: Int,
    val id: Int,
)
