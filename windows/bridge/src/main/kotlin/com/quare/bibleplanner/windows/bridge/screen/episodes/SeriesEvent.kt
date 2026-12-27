package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface SeriesEvent {
    @Serializable
    @SerialName("openEpisode")
    data class OpenEpisode(
        val episodeNumber: Int,
    ) : SeriesEvent

    @Serializable
    @SerialName("continue")
    data object Continue : SeriesEvent

    @Serializable
    @SerialName("setFinished")
    data class SetFinished(
        val episodeNumber: Int,
        val isFinished: Boolean,
    ) : SeriesEvent

    @Serializable
    @SerialName("download")
    data class Download(
        val episodeNumber: Int,
    ) : SeriesEvent

    @Serializable
    @SerialName("cancelDownload")
    data class CancelDownload(
        val episodeNumber: Int,
    ) : SeriesEvent

    @Serializable
    @SerialName("deleteDownload")
    data class DeleteDownload(
        val episodeNumber: Int,
    ) : SeriesEvent

    @Serializable
    @SerialName("celebrated")
    data class Celebrated(
        val episodeCount: Int,
    ) : SeriesEvent

    @Serializable
    @SerialName("retry")
    data object Retry : SeriesEvent

    @Serializable
    @SerialName("back")
    data object Back : SeriesEvent
}
