package com.quare.bibleplanner.core.episodes.data.model

import kotlinx.io.files.Path

// Why: null where the platform has no file system to keep downloads in (the browser).
internal data class EpisodeDownloadDirectory(
    val path: Path?,
)
