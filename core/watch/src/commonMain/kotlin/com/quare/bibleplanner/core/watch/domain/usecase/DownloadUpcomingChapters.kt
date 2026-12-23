package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.model.book.ChapterRef

fun interface DownloadUpcomingChapters {
    suspend operator fun invoke(chapters: List<ChapterRef>)
}
