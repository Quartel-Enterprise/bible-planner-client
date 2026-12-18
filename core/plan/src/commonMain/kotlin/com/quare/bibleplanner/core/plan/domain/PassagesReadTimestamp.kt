package com.quare.bibleplanner.core.plan.domain

import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.plan.PassageModel

/*
 * Why: a day completed from the reader or through the other plan has no reading date of its own
 * stored, and counts as read when its last chapter was.
 */
fun List<PassageModel>.findLatestReadTimestamp(books: List<BookDataModel>): Long? = flatMap { passage ->
    val bookChapters = books.find { it.id == passage.bookId }?.chapters.orEmpty()
    if (passage.chapters.isEmpty()) {
        bookChapters
    } else {
        passage.chapters.mapNotNull { chapter -> bookChapters.find { it.number == chapter.number } }
    }
}.mapNotNull { it.readUpdatedAt }.maxOrNull()
