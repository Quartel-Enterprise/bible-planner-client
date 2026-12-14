package com.quare.bibleplanner.core.episodes.di

import com.quare.bibleplanner.core.episodes.data.model.EpisodeDownloadDirectory
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.io.files.Path
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey

/*
 * Why: downloads can be fetched again, so they stay out of iCloud and Time Machine backups. The folder is created
 * here with the flag, and the store never deletes it (deleting every download only empties it), so it keeps it.
 */
@OptIn(ExperimentalForeignApi::class)
internal fun createExcludedFromBackupDirectory(parent: String): EpisodeDownloadDirectory {
    val path = Path(parent, EPISODE_DOWNLOADS_DIRECTORY).toString()
    NSFileManager.defaultManager.createDirectoryAtPath(
        path = path,
        withIntermediateDirectories = true,
        attributes = null,
        error = null,
    )
    NSURL.fileURLWithPath(path).setResourceValue(
        value = true,
        forKey = NSURLIsExcludedFromBackupKey,
        error = null,
    )
    return EpisodeDownloadDirectory(Path(path))
}
