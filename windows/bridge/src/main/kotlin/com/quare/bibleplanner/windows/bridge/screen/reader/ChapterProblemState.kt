package com.quare.bibleplanner.windows.bridge.screen.reader

import com.quare.bibleplanner.windows.bridge.screen.connection.ConnectionCause
import kotlinx.serialization.Serializable

// Why: either the connection, with its cause, or a computer with no room for the version.
@Serializable
internal data class ChapterProblemState(
    val cause: ConnectionCause?,
)
