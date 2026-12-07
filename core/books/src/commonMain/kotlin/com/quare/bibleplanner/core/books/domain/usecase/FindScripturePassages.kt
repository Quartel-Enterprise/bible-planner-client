package com.quare.bibleplanner.core.books.domain.usecase

import com.quare.bibleplanner.core.books.domain.model.reference.ScriptureReferenceSearch
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId

fun interface FindScripturePassages {
    operator fun invoke(
        query: String,
        books: List<BookDataModel>,
        bookNames: Map<BookId, String>,
    ): ScriptureReferenceSearch?
}
