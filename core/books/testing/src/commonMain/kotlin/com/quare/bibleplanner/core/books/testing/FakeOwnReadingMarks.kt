package com.quare.bibleplanner.core.books.testing

import com.quare.bibleplanner.core.books.domain.OwnReadingMarks

class FakeOwnReadingMarks(
    var hasMarked: Boolean = false,
) : OwnReadingMarks {
    private var isMarkingOutsideApp = false

    override fun onMarkedRead() {
        if (!isMarkingOutsideApp) hasMarked = true
    }

    override fun onSyncApplied() {
        hasMarked = false
    }

    override fun hasJustMarked(): Boolean = hasMarked && !isMarkingOutsideApp

    override suspend fun markOutsideApp(mark: suspend () -> Unit) {
        isMarkingOutsideApp = true
        mark()
        isMarkingOutsideApp = false
    }
}
