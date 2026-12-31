package com.quare.bibleplanner.windows.bridge.screen.cover

import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.serialization.Serializable

/*
 * Why: the two Lottie files as text, both null while there is no cover. A series' cover has no grey one. It says whose
 * they are, so a cell already showing another book leaves out what was on its way for the one before.
 */
@Serializable
internal data class CoverState(
    val book: BookId?,
    val kind: CoverKind?,
    val colored: String?,
    val grey: String?,
)
