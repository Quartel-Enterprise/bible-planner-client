package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface EpisodeNotice {
    @Serializable
    @SerialName("playbackFailed")
    data object PlaybackFailed : EpisodeNotice

    @Serializable
    @SerialName("downloadFailed")
    data class DownloadFailed(
        val isStorageFull: Boolean,
    ) : EpisodeNotice
}
