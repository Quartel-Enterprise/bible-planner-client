package com.quare.bibleplanner.feature.books.presentation.mapper

import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder
import com.quare.bibleplanner.core.search.presentation.sortedByName
import com.quare.bibleplanner.feature.books.presentation.model.BookPresentationModel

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

    fun sort(
        books: List<BookPresentationModel>,
        sortOrder: NameSortOrder?,
    ): List<BookPresentationModel> = books.sortedByName(
        sortOrder = sortOrder,
        nameOf = BookPresentationModel::name,
    )
}
