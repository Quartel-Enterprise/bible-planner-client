package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.Serializable

// Why: title is only there when the series names its parts; without it the app names the introduction or the range.
@Serializable
internal data class SeriesPartState(
    val isIntroduction: Boolean,
    val title: String?,
    val episodes: List<EpisodeState>,
)
