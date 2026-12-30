package com.quare.bibleplanner.feature.releasenotes.domain.utils

import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.utils.version.VersionComparator
import com.quare.bibleplanner.feature.releasenotes.domain.model.ReleaseNoteModel

/*
 * Why: the notes for every platform go back to before the Windows app existed, and tell of changes to what it never
 * had. Its first version changed nothing for who reads them there, so the notes start with the one after it.
 */
class PlatformVersionsFilter(
    private val platform: Platform,
    private val installed: String,
    private val firstWindowsVersion: String,
) {
    fun filter(notes: List<ReleaseNoteModel>): List<ReleaseNoteModel> = if (platform == Platform.Desktop.Windows) {
        notes.filter { note -> isAfterFirstVersion(note.version) }
    } else {
        notes
    }

    // Why: whether the page may say so. A later version can have no notes for Windows, and isn't the first one.
    fun isFirstVersion(): Boolean = platform == Platform.Desktop.Windows && !isAfterFirstVersion(installed)

    private fun isAfterFirstVersion(version: String): Boolean =
        VersionComparator.compare(version, firstWindowsVersion) > 0
}

// Why: the version the Microsoft Store publishes first. Another one that goes up in its place has to set it to itself.
internal const val FIRST_WINDOWS_VERSION = "2.18.0"
