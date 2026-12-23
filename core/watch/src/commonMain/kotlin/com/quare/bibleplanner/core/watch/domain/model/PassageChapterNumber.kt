package com.quare.bibleplanner.core.watch.domain.model

import com.quare.bibleplanner.core.model.plan.PassageModel

// Why: the plans only list whole books that have a single chapter.
internal const val WHOLE_BOOK_CHAPTER_NUMBER = 1

internal fun PassageModel.toChapterNumber(): Int = chapters
    .singleOrNull()
    ?.number
    ?: WHOLE_BOOK_CHAPTER_NUMBER
