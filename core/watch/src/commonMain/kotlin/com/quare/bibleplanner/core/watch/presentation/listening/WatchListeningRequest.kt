package com.quare.bibleplanner.core.watch.presentation.listening

import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningBlockReason
import com.quare.bibleplanner.core.model.book.ChapterLocationModel

// Why: what happens before the shared player has a session of its own to show.
internal sealed interface WatchListeningRequest {
    data object Loading : WatchListeningRequest

    data object WaitingForOutput : WatchListeningRequest

    data class Requesting(
        val chapter: ChapterLocationModel,
    ) : WatchListeningRequest

    data class Blocked(
        val reason: ChapterListeningBlockReason,
    ) : WatchListeningRequest

    data class Started(
        val chapter: ChapterLocationModel,
    ) : WatchListeningRequest
}
