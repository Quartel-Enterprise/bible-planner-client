package com.quare.bibleplanner.core.chapterlistening.domain.usecase

import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningPermissionModel
import com.quare.bibleplanner.core.model.book.ChapterLocationModel

/*
 * Why: for the platforms that can't offer a rewarded video, such as a watch. Asking spends the free chapter of the day
 * when that is what lets the chapter play, so it is called when the person asks to listen, never to draw a screen.
 */
fun interface RequestChapterListening {
    suspend operator fun invoke(chapter: ChapterLocationModel): ChapterListeningPermissionModel
}
