package com.quare.bibleplanner.core.chapterstudy.domain.model

sealed interface ChapterStudyBadgeModel {
    data object Generated : ChapterStudyBadgeModel

    // Why: shown to a free account with no study left, for which another one is a Pro feature.
    data object Pro : ChapterStudyBadgeModel

    // Why: apart from Pro, so a screen can stop offering it to who already has it.
    data object IncludedInPro : ChapterStudyBadgeModel

    data class Free(
        val remaining: Int,
    ) : ChapterStudyBadgeModel
}
