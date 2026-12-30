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
    private val firstWindowsVersion: String?,
) {
    fun filter(notes: List<ReleaseNoteModel>): List<ReleaseNoteModel> = if (platform == Platform.Desktop.Windows) {
        notes.filter { note -> isAfterFirstWindowsVersion(note.version) }
    } else {
        notes
    }

    // Why: whether the page may say so. A later version can have no notes for Windows, and isn't the first one.
    fun isFirstVersion(version: String = installedVersion): Boolean = !isAfterFirstWindowsVersion(version)

    private fun isAfterFirstWindowsVersion(version: String): Boolean =
        firstWindowsVersion != null && VersionComparator.compare(version, firstWindowsVersion) > 0
}

// Why: null while the Microsoft Store has published none. Set to that version by the first pull request after it.
internal val FIRST_WINDOWS_VERSION: String? = null
