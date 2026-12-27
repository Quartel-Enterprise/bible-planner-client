package com.quare.bibleplanner.windows.bridge.screen.reader

import kotlinx.serialization.Serializable

// Why: the limits of the lines are the shared code's, so the app is told whether a step still counts.
@Serializable
internal data class RulerState(
    val lines: Int,
    val canShrink: Boolean,
    val canGrow: Boolean,
)
