package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadsModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language

internal data class EpisodeRowContextModel(
    val bookId: BookId,
    val progress: List<EpisodeProgressModel>,
    val appLanguage: Language,
    val isPro: Boolean,
    val session: EpisodePlaybackSessionModel?,
    val downloads: EpisodeDownloadsModel,
)
