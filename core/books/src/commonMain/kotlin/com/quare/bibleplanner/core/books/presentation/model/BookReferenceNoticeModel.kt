package com.quare.bibleplanner.core.books.presentation.model

sealed interface BookReferenceNoticeModel {
    data class ChapterNotFound(
        val bookName: String,
        val chapterNumber: Int,
        val chapterCount: Int,
    ) : BookReferenceNoticeModel

    data class VerseNotFound(
        val bookName: String,
        val chapterNumber: Int,
        val verseNumber: Int,
        val verseCount: Int,
    ) : BookReferenceNoticeModel
}
