package com.quare.bibleplanner.core.covers.domain.usecase

import com.quare.bibleplanner.core.covers.domain.model.CoverAnimation
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.Flow

/*
 * Why: null while there is no cover to draw (the flag is off, no App Check token, nothing downloaded yet), and the
 * screen keeps today's icon. It holds a whole file, so observe it only for the covers near the screen.
 */
fun interface ObserveCover {
    operator fun invoke(
        bookId: BookId,
        kind: CoverKind,
    ): Flow<CoverAnimation?>
}
