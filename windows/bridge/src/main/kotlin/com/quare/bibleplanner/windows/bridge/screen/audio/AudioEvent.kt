package com.quare.bibleplanner.windows.bridge.screen.audio

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface AudioEvent {
    // Why: isAdvancing is false while the player is paused or still loads.
    @Serializable
    @SerialName("position")
    data class Position(
        val take: Int,
        val position: Long,
        val isAdvancing: Boolean,
    ) : AudioEvent

    @Serializable
    @SerialName("ended")
    data class Ended(
        val playbackId: Int,
    ) : AudioEvent

    @Serializable
    @SerialName("failed")
    data class Failed(
        val playbackId: Int,
        val isFileUnreadable: Boolean,
    ) : AudioEvent

    @Serializable
    @SerialName("press")
    data class Press(
        val button: MediaButton,
    ) : AudioEvent
}
