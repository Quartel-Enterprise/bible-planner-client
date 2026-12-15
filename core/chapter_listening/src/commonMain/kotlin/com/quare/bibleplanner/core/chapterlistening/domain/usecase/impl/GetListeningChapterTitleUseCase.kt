package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.books.util.getBookName
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.GetListeningChapterTitle
import com.quare.bibleplanner.core.model.book.ChapterLocationModel

internal class GetListeningChapterTitleUseCase : GetListeningChapterTitle {
    override suspend fun invoke(chapter: ChapterLocationModel): String =
        "${chapter.bookId.getBookName()} ${chapter.chapterNumber}"
}
