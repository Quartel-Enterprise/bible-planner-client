package com.quare.bibleplanner.core.watch.presentation.day

import com.quare.bibleplanner.core.model.plan.PassageModel

// Why: a row is one chapter of the day, or a whole book when the plan lists no chapters for it.
data class WatchDayPassageModel(
    val passageIndex: Int,
    val chapterIndex: Int?,
    val passage: PassageModel,
) {
    // Why: the plans only list whole books that have a single chapter.
    val chapterNumber: Int = passage.chapters
        .singleOrNull()
        ?.number
        ?: 1
}
