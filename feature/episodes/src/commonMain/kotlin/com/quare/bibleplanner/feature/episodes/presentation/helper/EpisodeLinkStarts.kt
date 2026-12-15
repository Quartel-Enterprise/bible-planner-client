package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeStartRequestModel

/*
 * Why: the player route only names its episode, so where and in which language a share link starts it waits here for
 * the episode's next start (the player the link opened starts it), which takes it once.
 */
internal class EpisodeLinkStarts {
    private var pending: EpisodeStartRequestModel? = null

    fun request(start: EpisodeStartRequestModel) {
        pending = start
    }

    fun takeOrNull(
        bookId: BookId,
        episodeNumber: Int,
    ): EpisodeStartRequestModel? {
        val start = pending?.takeIf { request -> request.bookId == bookId && request.episodeNumber == episodeNumber }
        if (start != null) pending = null
        return start
    }
}
