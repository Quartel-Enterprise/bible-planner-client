package com.quare.bibleplanner.core.watch.presentation.listening

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningDayModel
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayPassageModel

internal data class WatchListeningDay(
    val rows: List<WatchDayPassageModel>,
    val listeningDay: ListeningDayModel,
    val firstUnreadChapter: ChapterLocationModel?,
    // Why: a row that is a whole book is only read when its last chapter ends.
    val rowByLastChapter: Map<ChapterLocationModel, WatchDayPassageModel>,
)
