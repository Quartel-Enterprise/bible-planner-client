package com.quare.bibleplanner.windows.bridge.screen.cover

import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface CoverEvent {
    @Serializable
    @SerialName("show")
    data class Show(
        val book: BookId,
        val kind: CoverKind,
    ) : CoverEvent
}
