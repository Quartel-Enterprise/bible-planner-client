package com.quare.bibleplanner.feature.books.presentation.mapper

import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.utils.removeAccents
import com.quare.bibleplanner.feature.books.presentation.model.BookPresentationModel
import com.quare.bibleplanner.feature.books.presentation.model.BookSortOrder

internal class BookPresentationMapper {
    fun map(
        book: BookDataModel,
        name: String,
    ): BookPresentationModel {
        val totalChapters = book.chapters.size
        val readChapters = book.chapters.count { it.isRead }
        val progress = if (totalChapters > 0) readChapters.toFloat() / totalChapters else 0f
        return BookPresentationModel(
            id = book.id,
            name = name,
            chapterProgressText = "$readChapters / $totalChapters",
            progress = progress,
            percentageText = "${(progress * 100).toInt()}%",
            isCompleted = progress >= 1f,
            isFavorite = book.isFavorite,
        )
    }

    // Why: names sort without their accents, so "Êxodo" sits among the E books.
    fun sort(
        books: List<BookPresentationModel>,
        sortOrder: BookSortOrder?,
    ): List<BookPresentationModel> = when (sortOrder) {
        BookSortOrder.AlphabeticalAscending -> books.sortedBy { it.name.removeAccents() }
        BookSortOrder.AlphabeticalDescending -> books.sortedByDescending { it.name.removeAccents() }
        null -> books
    }
}
