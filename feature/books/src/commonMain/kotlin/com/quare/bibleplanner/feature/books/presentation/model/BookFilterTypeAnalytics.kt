package com.quare.bibleplanner.feature.books.presentation.model

internal fun BookFilterType.toAnalyticsValue(): String = when (this) {
    BookFilterType.OnlyRead -> "only_read"
    BookFilterType.OnlyUnread -> "only_unread"
    BookFilterType.Favorites -> "favorites"
}
