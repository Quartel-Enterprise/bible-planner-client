package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.episodes.domain.model.ActiveSceneModel
import com.quare.bibleplanner.core.model.book.BookId

/*
 * Why: the card shows the stage's picture as it plays, so scenes are the ones on at the position (empty until the
 * episode's files load); progress is null while the episode can't load, which has no place to show. isAudioOnly is the
 * player's choice of no picture, which leaves scenes empty, and the card draws what the player's stage shows then.
 * thumbnailUrl is the picture the playing episode came with, null until its files load: the drawing the lists show
 * when the device already had the series, else the painted thumbnail, whose URL carries the grant. The web's stage
 * dims the episode's picture under "Audio only", so its card does too.
 */
data class EpisodeMiniPlayerUiModel(
    val bookId: BookId,
    val episodeNumber: Int,
    val title: String,
    val seriesTitle: String,
    val scenes: List<ActiveSceneModel>,
    val isAudioOnly: Boolean,
    val thumbnailUrl: String?,
    val status: EpisodePlayerStatus,
    val progress: Float?,
)
