package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.Serializable

@Serializable
internal data class TranscriptLineState(
    val number: Int,
    val speakerName: String,
    val startSeconds: Double,
    val text: String,
)
