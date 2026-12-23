package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.chapterlistening.domain.controller.ChapterListeningController
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningStatusModel
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel

internal class IsWatchListeningActiveUseCase(
    private val controller: ChapterListeningController,
) : IsWatchListeningActive {
    override fun invoke(
        day: PlanDayLocationModel,
        chapter: ChapterLocationModel?,
    ): Boolean {
        val session = controller.state.value.session ?: return false
        val isAsked = if (chapter == null) session.day?.location == day else session.segment.chapter == chapter
        return isAsked && session.status != ListeningStatusModel.FINISHED
    }
}
