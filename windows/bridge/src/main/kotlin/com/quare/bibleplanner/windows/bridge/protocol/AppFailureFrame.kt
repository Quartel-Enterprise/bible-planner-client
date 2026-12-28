package com.quare.bibleplanner.windows.bridge.protocol

import kotlinx.serialization.Serializable

// Why: line is null in a build without its debug symbols.
@Serializable
internal data class AppFailureFrame(
    val type: String,
    val method: String,
    val line: Int?,
)
