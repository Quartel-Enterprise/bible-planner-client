package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.Serializable

// Why: a named part of the episode, which starts where one of its lines does.
@Serializable
internal data class EpisodePartState(
    val lineNumber: Int,
    val title: String,
    val startSeconds: Double,
)
