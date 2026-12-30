package com.quare.bibleplanner.core.books.testing

import com.quare.bibleplanner.core.books.domain.OwnReadingMarks

class FakeOwnReadingMarks(
    var hasMarked: Boolean = false,
) : OwnReadingMarks {
    override fun onMarkedRead() {
        hasMarked = true
    }

    override fun onSyncApplied() {
        hasMarked = false
    }

    override fun hasJustMarked(): Boolean = hasMarked
}
