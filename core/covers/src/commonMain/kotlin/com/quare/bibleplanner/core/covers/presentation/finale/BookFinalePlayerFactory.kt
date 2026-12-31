package com.quare.bibleplanner.core.covers.presentation.finale

import com.quare.bibleplanner.core.covers.domain.model.BookFinaleSurface
import com.quare.bibleplanner.core.covers.domain.usecase.MarkBookFinaleSeen
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope

class BookFinalePlayerFactory(
    private val markBookFinaleSeen: MarkBookFinaleSeen,
    private val applicationScope: ApplicationScope,
    private val trackEvent: TrackEvent,
) {
    fun create(
        bookId: BookId,
        surface: BookFinaleSurface,
    ): BookFinalePlayer = BookFinalePlayer(
        bookId = bookId,
        surface = surface,
        markBookFinaleSeen = markBookFinaleSeen,
        applicationScope = applicationScope,
        trackEvent = trackEvent,
    )
}
