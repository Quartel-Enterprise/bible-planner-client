package com.quare.bibleplanner.core.watch.presentation.day

import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.watch.domain.model.toChapterNumber

// Why: a row is one chapter of the day, or a whole book when the plan lists no chapters for it.
data class WatchDayPassageModel(
    val passageIndex: Int,
    val chapterIndex: Int?,
    val passage: PassageModel,
) {
    val chapterNumber: Int = passage.toChapterNumber()
}
