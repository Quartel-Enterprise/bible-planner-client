package com.quare.bibleplanner.android.feature.episodes

// Why: "Autoplay is on" or "off" over the picture after the switch flips; id restarts its timer on a second flip.
internal data class StageAutoPlayFeedback(
    val isEnabled: Boolean,
    val id: Int,
)
