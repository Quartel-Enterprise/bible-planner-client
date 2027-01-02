package com.quare.bibleplanner.windows.bridge.screen.downloads

import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Why: the notification of a download that ended was clicked.
@Serializable
internal sealed interface DownloadsEvent {
    @Serializable
    @SerialName("openVersions")
    data class OpenVersions(
        val isSuccess: Boolean,
    ) : DownloadsEvent

    @Serializable
    @SerialName("openSeries")
    data class OpenSeries(
        val bookId: BookId,
    ) : DownloadsEvent
}
