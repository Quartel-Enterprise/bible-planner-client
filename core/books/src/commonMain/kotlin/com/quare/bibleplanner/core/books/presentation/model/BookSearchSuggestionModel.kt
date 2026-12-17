package com.quare.bibleplanner.core.books.presentation.model

import com.quare.bibleplanner.core.model.book.BookId

data class BookSearchSuggestionModel(
    val id: BookId,
    val name: String,
)
