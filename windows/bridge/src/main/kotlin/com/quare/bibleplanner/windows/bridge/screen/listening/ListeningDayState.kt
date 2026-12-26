package com.quare.bibleplanner.windows.bridge.screen.listening

import kotlinx.serialization.Serializable

// Why: which of today's chapters is playing, from 1.
@Serializable
internal data class ListeningDayState(
    val chapter: Int,
    val chapterCount: Int,
)
