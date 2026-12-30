package com.quare.bibleplanner.core.books.domain

/*
 * Why: the reading flows emit alike for a chapter marked here and for one the sync brings, and only
 * the first is something the person just did.
 */
interface OwnReadingMarks {
    fun onMarkedRead()

    // Why: what a sync brings right after a mark is not part of it.
    fun onSyncApplied()

    fun hasJustMarked(): Boolean
}
