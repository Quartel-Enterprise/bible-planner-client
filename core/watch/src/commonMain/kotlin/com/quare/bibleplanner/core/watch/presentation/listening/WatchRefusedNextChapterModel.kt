package com.quare.bibleplanner.core.watch.presentation.listening

import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningBlockReason
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSegmentModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSessionModel

// Why: it holds what was playing at the refusal, which the refusal covers only while that still plays.
internal data class WatchRefusedNextChapterModel(
    val playingSegment: ListeningSegmentModel,
    val reason: ChapterListeningBlockReason,
) {
    fun isOver(session: ListeningSessionModel?): Boolean = session?.segment == playingSegment
}
