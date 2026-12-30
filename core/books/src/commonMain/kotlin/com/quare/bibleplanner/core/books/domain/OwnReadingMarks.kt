package com.quare.bibleplanner.core.books.domain

/*
 * Why: the reading flows emit alike for a chapter marked here and for one the sync brings, and only
 * the first is something the person just did.
 */
interface OwnReadingMarks {
    fun onMarkedRead()

    fun hasJustMarked(): Boolean
}
