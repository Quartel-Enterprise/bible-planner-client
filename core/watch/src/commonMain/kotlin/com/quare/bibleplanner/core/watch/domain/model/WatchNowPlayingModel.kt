package com.quare.bibleplanner.core.watch.domain.model

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel

// Why: what the shared player has on, playing or paused, with what opens its screen again.
sealed interface WatchNowPlayingModel {
    val title: String
    val isPlaying: Boolean

    // Why: as in the player's screen, no rowIndex means the reading of the whole day.
    data class Listening(
        override val title: String,
        override val isPlaying: Boolean,
        val day: PlanDayLocationModel,
        val rowIndex: Int?,
    ) : WatchNowPlayingModel

    data class Episode(
        override val title: String,
        override val isPlaying: Boolean,
        val bookId: BookId,
        val episodeNumber: Int,
    ) : WatchNowPlayingModel
}
