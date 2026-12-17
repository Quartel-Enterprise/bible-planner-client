package com.quare.bibleplanner.core.books.presentation.model

// Why: the testament a list of books shows, both for the Books tab and the Episodes tab; All keeps both.
enum class BookTestamentFilter(
    val testament: BookTestament?,
) {
    All(testament = null),
    OldTestament(testament = BookTestament.OldTestament),
    NewTestament(testament = BookTestament.NewTestament),
}
