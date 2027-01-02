package com.quare.bibleplanner.windows.bridge.screen.listening

import kotlinx.serialization.Serializable

// Why: key is named as ListeningSkipKey's is, and seconds go back when negative.
@Serializable
internal data class SkipKeyState(
    val key: String,
    val seconds: Int,
)
