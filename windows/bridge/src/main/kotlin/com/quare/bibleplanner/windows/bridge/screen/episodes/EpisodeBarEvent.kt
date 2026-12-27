package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface EpisodeBarEvent {
    @Serializable
    @SerialName("open")
    data object Open : EpisodeBarEvent

    @Serializable
    @SerialName("playPause")
    data object PlayPause : EpisodeBarEvent

    @Serializable
    @SerialName("close")
    data object Close : EpisodeBarEvent
}
