package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.Serializable

@Serializable
internal data class ProContinuationState(
    val bookName: String,
    val episodeNumber: Int,
    val title: String,
)
