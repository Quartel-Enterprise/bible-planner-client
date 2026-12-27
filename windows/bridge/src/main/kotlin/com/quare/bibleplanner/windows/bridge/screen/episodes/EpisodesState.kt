package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.Serializable

// Why: loaded is only set with the Loaded content.
@Serializable
internal data class EpisodesState(
    val content: EpisodesContent,
    val loaded: LoadedEpisodesState?,
)
