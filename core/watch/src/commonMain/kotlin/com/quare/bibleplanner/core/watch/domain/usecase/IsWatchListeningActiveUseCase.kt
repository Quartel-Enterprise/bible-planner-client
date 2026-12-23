package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.chapterlistening.domain.controller.ChapterListeningController
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSegmentModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningStatusModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel

internal class IsWatchListeningActiveUseCase(
    private val controller: ChapterListeningController,
) : IsWatchListeningActive {
    override fun invoke(
        day: PlanDayLocationModel,
        segment: ListeningSegmentModel?,
    ): Boolean {
        val session = controller.state.value.session ?: return false
        val isAsked = if (segment == null) session.day?.location == day else session.segment == segment
        return isAsked && !session.isOver()
    }

    // Why: a session stopped at the free limit has nothing to go on with, and only a new request finds out it was lifted.
    private fun ListeningSessionModel.isOver(): Boolean = when (status) {
        ListeningStatusModel.FINISHED -> true
        ListeningStatusModel.NEXT_LOCKED, ListeningStatusModel.LIMIT_REACHED -> finishedChapter == null
        else -> false
    }
}
