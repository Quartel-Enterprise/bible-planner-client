package com.quare.bibleplanner.core.chapterstudy.domain.model

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause

sealed interface ChapterStudyGenerationStatus {
    data object Generating : ChapterStudyGenerationStatus

    data class Done(
        val study: ChapterStudyModel,
    ) : ChapterStudyGenerationStatus

    data class Failed(
        val isLimitReached: Boolean,
        val cause: ConnectionFailureCause?,
    ) : ChapterStudyGenerationStatus
}
