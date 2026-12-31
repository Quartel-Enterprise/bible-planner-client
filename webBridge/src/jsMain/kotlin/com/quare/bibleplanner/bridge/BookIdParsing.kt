package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.book.BookId

// Why: TypeScript names a book by its BookId name ("GEN"); one this app doesn't know (a newer web build) is null.
internal fun String.toBookIdOrNull(): BookId? = BookId.entries.firstOrNull { it.name == this }
