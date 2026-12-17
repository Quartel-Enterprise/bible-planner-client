package com.quare.bibleplanner.core.books.presentation.model

fun BookTestamentFilter.toAnalyticsValue(): String = when (this) {
    BookTestamentFilter.All -> "all"
    BookTestamentFilter.OldTestament -> "old"
    BookTestamentFilter.NewTestament -> "new"
}
