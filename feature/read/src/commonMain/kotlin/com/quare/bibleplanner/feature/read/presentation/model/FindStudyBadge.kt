package com.quare.bibleplanner.feature.read.presentation.model

import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyBadgeModel
import com.quare.bibleplanner.core.model.book.ChapterRef

fun List<ReadChapterStudyBadgeUiModel>.findStudyBadgeOrNull(chapter: ChapterRef): ChapterStudyBadgeModel? =
    find { studyBadge ->
        studyBadge.chapter.bookId == chapter.bookId && studyBadge.chapter.chapterNumber == chapter.chapterNumber
    }?.badge
