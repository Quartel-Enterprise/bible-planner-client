package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface EpisodePlayerAction {
    @Serializable
    @SerialName("frame")
    data class Frame(
        val frame: PlayerFrameState,
    ) : EpisodePlayerAction

    @Serializable
    @SerialName("notice")
    data class Notice(
        val notice: EpisodeNotice,
    ) : EpisodePlayerAction
}
