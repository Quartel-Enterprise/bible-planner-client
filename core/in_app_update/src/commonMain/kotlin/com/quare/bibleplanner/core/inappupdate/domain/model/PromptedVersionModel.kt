package com.quare.bibleplanner.core.inappupdate.domain.model

import com.quare.bibleplanner.core.utils.version.VersionComparator

data class PromptedVersionModel(
    val versionId: String,
    val promptCount: Int,
) {
    fun isOlderThan(otherVersionId: String): Boolean = VersionComparator.compare(
        v1 = otherVersionId,
        v2 = versionId,
    ) > 0
}
