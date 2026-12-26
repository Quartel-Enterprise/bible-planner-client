package com.quare.bibleplanner.windows.bridge.screen.listening

import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface ReaderListeningEvent {
    @Serializable
    @SerialName("listen")
    data class Listen(
        val bookId: BookId,
        val chapterNumber: Int,
    ) : ReaderListeningEvent

    @Serializable
    @SerialName("dismissFinished")
    data object DismissFinished : ReaderListeningEvent
}
