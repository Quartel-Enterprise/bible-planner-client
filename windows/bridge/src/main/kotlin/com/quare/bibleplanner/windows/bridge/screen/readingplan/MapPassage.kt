package com.quare.bibleplanner.windows.bridge.screen.readingplan

import com.quare.bibleplanner.core.model.plan.PassageModel

internal fun PassageModel.toState(): PassageState = PassageState(
    bookId = bookId.name,
    chapterRanges = chapterRanges,
)
