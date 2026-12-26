package com.quare.bibleplanner.windows.bridge.screen.listening

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface MiniPlayerEvent {
    @Serializable
    @SerialName("open")
    data object Open : MiniPlayerEvent

    @Serializable
    @SerialName("playPause")
    data object PlayPause : MiniPlayerEvent

    @Serializable
    @SerialName("nextVerse")
    data object NextVerse : MiniPlayerEvent

    // Why: what solves why the chapter can't play: signing in, or trying again.
    @Serializable
    @SerialName("solve")
    data object Solve : MiniPlayerEvent

    @Serializable
    @SerialName("unlock")
    data object Unlock : MiniPlayerEvent

    @Serializable
    @SerialName("close")
    data object Close : MiniPlayerEvent
}
