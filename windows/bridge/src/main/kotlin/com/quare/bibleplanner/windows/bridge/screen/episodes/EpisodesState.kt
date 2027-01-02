package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.windows.bridge.screen.connection.ConnectionCause
import kotlinx.serialization.Serializable

// Why: loaded is only set with the Loaded content.
@Serializable
internal data class EpisodesState(
    val content: EpisodesContent,
    val loaded: LoadedEpisodesState?,
    // Why: set with a Failed content that the connection explains.
    val failureCause: ConnectionCause?,
)
