package com.quare.bibleplanner.feature.bibleversion.presentation.helper

import com.quare.bibleplanner.core.books.domain.model.BibleModel
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import com.quare.bibleplanner.core.search.domain.text.toLowercaseWithoutAccents
import com.quare.bibleplanner.core.search.domain.usecase.MatchNames
import com.quare.bibleplanner.core.search.presentation.NameSearch
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionFilterType

// Why: the name search the books and the episodes share, so a typo still finds its version; one per ViewModel.
internal class BibleVersionMatcher(
    matchNames: MatchNames,
) {
    private val nameSearch = NameSearch<String>(matchNames)
    private var lastMatch: Pair<MatchKey, Set<String>>? = null

    /*
     * Why: the names are those of every version and the filters apply after, so a name a filter hides finds nothing
     * instead of being "corrected" to a version it shows. The abbreviation ("NVI") matches as typed, with no typo.
     */
    fun findMatchingIds(
        query: String,
        bibles: List<BibleModel>,
        activeFilters: Set<BibleVersionFilterType>,
    ): Set<String> {
        // Why: a download's progress updates the list many times a second without changing what matches.
        val key = MatchKey(
            query = query,
            activeFilters = activeFilters,
            versions = bibles.map { bible ->
                MatchedVersion(
                    id = bible.version.id,
                    name = bible.version.name,
                    language = bible.version.language,
                    isDownloaded = bible.downloadStatus == DownloadStatusModel.Downloaded,
                )
            },
        )
        lastMatch?.takeIf { (lastKey, _) -> lastKey == key }?.let { (_, ids) -> return ids }
        return findIdsMatching(
            query = query,
            bibles = bibles,
            activeFilters = activeFilters,
        ).also { ids -> lastMatch = key to ids }
    }

    private fun findIdsMatching(
        query: String,
        bibles: List<BibleModel>,
        activeFilters: Set<BibleVersionFilterType>,
    ): Set<String> {
        val allowed = bibles.filter { bible -> isAllowed(bible, activeFilters) }
        if (query.isBlank()) return allowed.map { bible -> bible.version.id }.toSet()
        val typed = query.trim().toLowercaseWithoutAccents()
        val abbreviationIds = bibles
            .filter { bible ->
                bible.version.id
                    .toLowercaseWithoutAccents()
                    .contains(typed)
            }.map { bible -> bible.version.id }
        val result = nameSearch.search(
            query = query,
            names = bibles.associate { bible -> bible.version.id to bible.version.name },
        )
        // Why: an abbreviation typed right beats a version whose name is only close to it.
        val matchingIds = if (result.correction != null && abbreviationIds.isNotEmpty()) {
            abbreviationIds.toSet()
        } else {
            result.ids + abbreviationIds
        }
        return allowed
            .map { bible -> bible.version.id }
            .filter { id -> id in matchingIds }
            .toSet()
    }

    private fun isAllowed(
        bible: BibleModel,
        activeFilters: Set<BibleVersionFilterType>,
    ): Boolean {
        val languages = activeFilters.filterIsInstance<BibleVersionFilterType.ByLanguage>()
        val matchesLanguage =
            languages.isEmpty() || languages.any { filter -> filter.language == bible.version.language }
        val matchesDownload = BibleVersionFilterType.Downloaded !in activeFilters ||
            bible.downloadStatus == DownloadStatusModel.Downloaded
        return matchesLanguage && matchesDownload
    }
}
