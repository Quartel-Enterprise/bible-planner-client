package com.quare.bibleplanner.feature.releasenotes.domain.utils

import com.quare.bibleplanner.core.utils.version.VersionComparator
import com.quare.bibleplanner.feature.releasenotes.domain.model.ReleaseNoteModel

object ReleaseNoteVersionComparator : Comparator<ReleaseNoteModel> {
    override fun compare(
        a: ReleaseNoteModel,
        b: ReleaseNoteModel,
    ): Int = VersionComparator.compare(a.version, b.version)
}
