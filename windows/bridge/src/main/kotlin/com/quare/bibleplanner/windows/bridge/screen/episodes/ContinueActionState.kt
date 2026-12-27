package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import kotlinx.serialization.Serializable

@Serializable
internal data class ContinueActionState(
    val episodeNumber: Int,
    val kind: ContinueEpisodeKind,
)
