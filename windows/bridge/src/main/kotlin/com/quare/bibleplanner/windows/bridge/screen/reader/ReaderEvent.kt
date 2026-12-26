package com.quare.bibleplanner.windows.bridge.screen.reader

import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface ReaderEvent {
    @Serializable
    @SerialName("back")
    data object Back : ReaderEvent

    @Serializable
    @SerialName("retry")
    data object Retry : ReaderEvent

    @Serializable
    @SerialName("toggleRead")
    data class ToggleRead(
        val bookId: BookId,
        val chapterNumber: Int,
    ) : ReaderEvent

    @Serializable
    @SerialName("openPrevious")
    data object OpenPrevious : ReaderEvent

    @Serializable
    @SerialName("openNext")
    data object OpenNext : ReaderEvent

    @Serializable
    @SerialName("openAppearance")
    data object OpenAppearance : ReaderEvent

    @Serializable
    @SerialName("openVersions")
    data object OpenVersions : ReaderEvent

    @Serializable
    @SerialName("download")
    data object Download : ReaderEvent

    @Serializable
    @SerialName("showChapter")
    data class ShowChapter(
        val bookId: BookId,
        val chapterNumber: Int,
    ) : ReaderEvent

    @Serializable
    @SerialName("reachStart")
    data object ReachStart : ReaderEvent

    @Serializable
    @SerialName("reachEnd")
    data object ReachEnd : ReaderEvent

    @Serializable
    @SerialName("finishFocus")
    data object FinishFocus : ReaderEvent
}
