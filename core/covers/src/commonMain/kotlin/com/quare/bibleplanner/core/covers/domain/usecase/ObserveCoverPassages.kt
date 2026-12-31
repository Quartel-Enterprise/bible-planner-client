package com.quare.bibleplanner.core.covers.domain.usecase

import com.quare.bibleplanner.core.books.domain.model.reference.ScripturePassage
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.Flow

/*
 * Why: the passages behind the wide cover, in the book's order, empty while they aren't known. The finale's joins them
 * only once it was seen. ScripturePassage.toTitle writes one, and toReadNavRoute opens it.
 * It is for the finale's sheet, which opens over the reader, the day or the plan: none of them observes the book.
 */
fun interface ObserveCoverPassages {
    operator fun invoke(bookId: BookId): Flow<List<ScripturePassage>>
}
