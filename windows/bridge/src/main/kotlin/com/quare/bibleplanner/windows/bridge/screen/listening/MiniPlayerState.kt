package com.quare.bibleplanner.windows.bridge.screen.listening

import kotlinx.serialization.Serializable

// Why: session is null while nothing plays, which hides the bar.
@Serializable
internal data class MiniPlayerState(
    val session: ListeningSessionState?,
)
