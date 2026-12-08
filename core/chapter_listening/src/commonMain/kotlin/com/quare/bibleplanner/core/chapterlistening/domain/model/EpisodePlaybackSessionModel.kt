package com.quare.bibleplanner.core.chapterlistening.domain.model

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlin.time.Duration

// Why: [media] is null while the episode's files are being fetched; the stage reads its timeline from it.
data class EpisodePlaybackSessionModel(
    val bookId: BookId,
    val episode: Int,
    val language: Language,
    val title: String,
    val seriesTitle: String,
    val media: EpisodeMediaModel?,
    val position: Duration,
    val duration: Duration,
    val status: EpisodePlaybackStatusModel,
    val failure: EpisodeFailureModel?,
) {
    val isPlaying: Boolean
        get() = status == EpisodePlaybackStatusModel.PLAYING || status == EpisodePlaybackStatusModel.PREPARING
}
