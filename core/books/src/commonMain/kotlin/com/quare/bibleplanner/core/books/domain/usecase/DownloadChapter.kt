package com.quare.bibleplanner.core.books.domain.usecase

import com.quare.bibleplanner.core.model.book.ChapterRef

fun interface DownloadChapter {
    suspend operator fun invoke(chapter: ChapterRef): Result<Unit>
}
