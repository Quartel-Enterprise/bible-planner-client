package com.quare.bibleplanner.windows.bridge.screen.downloads

import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Why: id names the notification, so what comes later for the same download takes its place or takes it away.
@Serializable
internal sealed interface DownloadsAction {
    @Serializable
    @SerialName("versionEnded")
    data class VersionEnded(
        val id: String,
        val name: String,
        val isSuccess: Boolean,
    ) : DownloadsAction

    @Serializable
    @SerialName("episodeEnded")
    data class EpisodeEnded(
        val id: String,
        val bookId: BookId,
        val episode: Int,
        val isSuccess: Boolean,
    ) : DownloadsAction

    @Serializable
    @SerialName("dismiss")
    data class Dismiss(
        val id: String,
    ) : DownloadsAction

    @Serializable
    @SerialName("dismissEpisodes")
    data object DismissEpisodes : DownloadsAction
}
