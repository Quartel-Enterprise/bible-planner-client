package com.quare.bibleplanner.windows.bridge.screen.study

import kotlinx.serialization.Serializable

@Serializable
internal data class BackgroundStudyState(
    val key: String,
    val reading: String,
    val phase: Int,
    val isReady: Boolean,
)
