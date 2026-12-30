package com.quare.bibleplanner.feature.releasenotes.domain.utils

import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.utils.version.VersionComparator
import com.quare.bibleplanner.feature.releasenotes.domain.model.ReleaseNoteModel

/*
 * Why: the notes for every platform go back to before the Windows app existed, and tell of changes to what it never
 * had. Its first version changed nothing for who reads them there, so the notes start with the one after it. A build
 * that doesn't know the first version takes itself for it, so the first one still tells what comes out after it.
 */
class PlatformVersionsFilter(
    private val platform: Platform,
    private val installed: String,
    firstWindowsVersion: String?,
) {
    private val firstVersion: String = firstWindowsVersion ?: installed

    fun filter(notes: List<ReleaseNoteModel>): List<ReleaseNoteModel> = if (platform == Platform.Desktop.Windows) {
        notes.filter { note -> isAfterFirstVersion(note.version) }
    } else {
        notes
    }

    // Why: whether the page may say so. A later version can have no notes for Windows, and isn't the first one.
    fun isFirstVersion(): Boolean = platform == Platform.Desktop.Windows && !isAfterFirstVersion(installed)

    private fun isAfterFirstVersion(version: String): Boolean = VersionComparator.compare(version, firstVersion) > 0
}

// Why: null while the Microsoft Store has published none. Set to that version by the first pull request after it.
internal val FIRST_WINDOWS_VERSION: String? = null
