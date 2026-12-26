package com.quare.bibleplanner.windows.bridge.screen.books

import kotlinx.serialization.Serializable

// Why: loaded is null while the books load, and while the app content hasn't filled the books table yet.
@Serializable
internal data class BooksState(
    val loaded: LoadedBooksState?,
)
