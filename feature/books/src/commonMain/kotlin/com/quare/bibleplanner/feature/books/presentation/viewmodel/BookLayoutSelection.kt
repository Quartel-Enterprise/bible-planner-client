package com.quare.bibleplanner.feature.books.presentation.viewmodel

import com.quare.bibleplanner.feature.books.presentation.model.BookLayoutFormat

/*
 * Why: a pick shows at once and is saved after, and the preferences may still deliver an older value meanwhile (two
 * zooms in a row, or the books changing during the write). Applying it would snap the grid back a step.
 */
internal class BookLayoutSelection {
    // Why: whoever never picked a format sees the default, and nothing saves it as a pick.
    var current: BookLayoutFormat = BookLayoutFormat.GridMedium
        private set

    private var pending: BookLayoutFormat? = null

    fun select(format: BookLayoutFormat) {
        if (format != current) pending = format
        current = format
    }

    // Why: an unknown name, saved by a newer version of the app, is ignored.
    fun restore(persistedName: String?) {
        val persisted = BookLayoutFormat.entries.find { it.name == persistedName } ?: return
        if (pending == null || pending == persisted) {
            current = persisted
            pending = null
        }
    }
}
