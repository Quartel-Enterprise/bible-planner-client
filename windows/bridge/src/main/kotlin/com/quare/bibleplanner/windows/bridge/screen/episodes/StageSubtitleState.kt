package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.Serializable

@Serializable
internal data class StageSubtitleState(
    val text: String,
    val speakerName: String?,
)
