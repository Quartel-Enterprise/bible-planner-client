package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.core.model.book.BookId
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

    // Why: the app opens the list by itself, so this only counts it.
    @Serializable
    @SerialName("openDownloads")
    data object OpenDownloads : SeriesEvent

    @Serializable
    @SerialName("deleteListedDownload")
    data class DeleteListedDownload(
        val bookId: BookId,
        val episodeNumber: Int,
        val language: String,
    ) : SeriesEvent

    @Serializable
    @SerialName("deleteAllDownloads")
    data object DeleteAllDownloads : SeriesEvent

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
