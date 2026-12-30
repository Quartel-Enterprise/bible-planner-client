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

    /*
     * Why: a reminder's button marks a day over whatever the app shows, so what it marks is no moment to
     * celebrate there.
     */
    suspend fun markOutsideApp(mark: suspend () -> Unit)
}
