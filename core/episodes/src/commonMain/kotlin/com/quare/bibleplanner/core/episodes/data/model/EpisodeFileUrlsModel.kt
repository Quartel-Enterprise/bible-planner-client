package com.quare.bibleplanner.core.episodes.data.model

// Why: every file an episode plays in one language, resolved against its folder, before any grant is added.
internal data class EpisodeFileUrlsModel(
    val audio: String,
    // Why: the painted thumbnail, whose place on the device the episode's drawing takes.
    val thumbnail: String?,
    val others: List<String>,
)
