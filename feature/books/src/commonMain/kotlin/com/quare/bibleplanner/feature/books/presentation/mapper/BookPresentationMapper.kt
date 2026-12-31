package com.quare.bibleplanner.feature.books.presentation.mapper

import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder
import com.quare.bibleplanner.core.search.presentation.sortByName
import com.quare.bibleplanner.feature.books.presentation.model.BookCoverPresentationModel
import com.quare.bibleplanner.feature.books.presentation.model.BookPresentationModel

internal class BookPresentationMapper {
    fun map(
        books: List<BookDataModel>,
        names: Map<BookId, String>,
        getCoverOrNull: (BookDataModel) -> BookCoverPresentationModel?,
    ): List<BookPresentationModel> = books.map { book ->
        mapBook(
            book = book,
            name = names[book.id] ?: book.id.name,
            cover = getCoverOrNull(book),
        )
    }

    private fun mapBook(
        book: BookDataModel,
        name: String,
        cover: BookCoverPresentationModel?,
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
            cover = cover,
        )
    }

    fun sort(
        books: List<BookPresentationModel>,
        sortOrder: NameSortOrder?,
    ): List<BookPresentationModel> = books.sortByName(
        sortOrder = sortOrder,
        nameOf = BookPresentationModel::name,
    )
}
