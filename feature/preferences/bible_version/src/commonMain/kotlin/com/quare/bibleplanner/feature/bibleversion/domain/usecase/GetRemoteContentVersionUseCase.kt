package com.quare.bibleplanner.feature.bibleversion.domain.usecase

import com.quare.bibleplanner.core.books.domain.repository.BibleVersionRepository

class GetRemoteContentVersionUseCase(
    private val bibleVersionRepository: BibleVersionRepository,
) {
    /*
     * Why: empty only for a version listed without one, whose books have no files and are asked for chapter by chapter.
     * A list that can't be loaded, or that came without this version because its entry failed, must not pass for that.
     */
    suspend operator fun invoke(versionId: String): String = bibleVersionRepository
        .getVersions(forceRefresh = true)
        .getOrThrow()
        .find { it.id.equals(versionId, ignoreCase = true) }
        ?.version
        ?: error("$versionId is not in the remote list of versions")
}
