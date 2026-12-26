package com.quare.bibleplanner.windows.bridge.screen.listening

import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningWordTarget
import kotlinx.serialization.Serializable

// Why: the word being read, by its place in the verse or its heading; the chapter's title has none.
@Serializable
internal data class ListeningWordState(
    val target: ListeningWordTarget,
    val start: Int,
    val end: Int,
)
