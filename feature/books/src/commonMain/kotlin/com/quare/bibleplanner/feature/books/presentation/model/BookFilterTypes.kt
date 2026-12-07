package com.quare.bibleplanner.feature.books.presentation.model

// Why: only read and only unread exclude each other, so turning one on turns the other off.
internal fun Set<BookFilterType>.toggle(filterType: BookFilterType): Set<BookFilterType> = when {
    filterType in this -> this - filterType
    filterType == BookFilterType.OnlyRead -> this - BookFilterType.OnlyUnread + filterType
    filterType == BookFilterType.OnlyUnread -> this - BookFilterType.OnlyRead + filterType
    else -> this + filterType
}

internal fun Set<BookFilterType>.toFilterOptions(): List<BookFilterOption> = BookFilterType.entries.map { type ->
    BookFilterOption(
        type = type,
        isSelected = type in this,
    )
}
