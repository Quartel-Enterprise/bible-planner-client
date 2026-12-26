package com.quare.bibleplanner.windows.bridge.screen.books

import kotlinx.serialization.Serializable

@Serializable
internal data class BookGroupState(
    val key: String,
    val books: List<BookState>,
)
