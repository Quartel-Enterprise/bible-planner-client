package com.quare.bibleplanner.core.episodes.di

import com.quare.bibleplanner.core.episodes.data.model.EpisodeDownloadDirectory
import com.quare.bibleplanner.core.utils.createDirectoryExcludedFromBackup
import kotlinx.io.files.Path

internal fun createEpisodeDownloadDirectory(parent: String): EpisodeDownloadDirectory {
    val path = Path(parent, EPISODE_DOWNLOADS_DIRECTORY)
    createDirectoryExcludedFromBackup(path.toString())
    return EpisodeDownloadDirectory(path)
}
