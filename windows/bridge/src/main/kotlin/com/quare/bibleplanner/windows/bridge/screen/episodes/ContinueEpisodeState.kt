package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import kotlinx.serialization.Serializable

@Serializable
internal data class ContinueEpisodeState(
    val bookName: String,
    val episodeNumber: Int,
    val title: String,
    val imageUrl: String?,
    val percent: Int,
    val kind: ContinueEpisodeKind,
    val isLocked: Boolean,
)
