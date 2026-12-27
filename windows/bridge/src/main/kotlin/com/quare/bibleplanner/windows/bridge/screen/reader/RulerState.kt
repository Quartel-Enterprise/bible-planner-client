package com.quare.bibleplanner.windows.bridge.screen.reader

import kotlinx.serialization.Serializable

// Why: how many lines the band lights, and whether it can take one less or one more.
@Serializable
internal data class RulerState(
    val lines: Int,
    val canShrink: Boolean,
    val canGrow: Boolean,
)
