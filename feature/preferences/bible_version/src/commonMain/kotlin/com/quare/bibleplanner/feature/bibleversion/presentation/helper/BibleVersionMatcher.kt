package com.quare.bibleplanner.feature.bibleversion.presentation.helper

import com.quare.bibleplanner.core.books.domain.model.BibleModel
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import com.quare.bibleplanner.core.search.domain.text.toLowercaseWithoutAccents
import com.quare.bibleplanner.core.search.domain.usecase.MatchNames
import com.quare.bibleplanner.core.search.presentation.NameSearch
import com.quare.bibleplanner.core.search.presentation.buildSearchCorrection
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionFilterType

// Why: the name search the books and the episodes share, so a typo still finds its version; one per ViewModel.
internal class BibleVersionMatcher(
    matchNames: MatchNames,
) {
    private val nameSearch = NameSearch<String>(matchNames)
    private var lastMatch: Pair<MatchKey, BibleVersionMatch>? = null

    /*
     * Why: the names are those of every version and the filters apply after, so a name a filter hides finds nothing
     * instead of being "corrected" to a version it shows. The abbreviation ("NVI") matches as typed, with no typo.
     */
    fun findMatch(
        query: String,
        bibles: List<BibleModel>,
        activeFilters: Set<BibleVersionFilterType>,
        pinnedVersionId: String?,
    ): BibleVersionMatch {
        // Why: a download's progress updates the list many times a second without changing what matches.
        val key = MatchKey(
            query = query,
            activeFilters = activeFilters,
            pinnedVersionId = pinnedVersionId,
            versions = bibles.map { bible ->
                MatchedVersion(
                    id = bible.version.id,
                    name = bible.version.name,
                    language = bible.version.language,
                    isDownloaded = bible.downloadStatus == DownloadStatusModel.Downloaded,
                )
            },
        )
        lastMatch?.takeIf { (lastKey, _) -> lastKey == key }?.let { (_, match) -> return match }
        return findMatching(
            query = query,
            bibles = bibles,
            activeFilters = activeFilters,
            pinnedVersionId = pinnedVersionId,
        ).also { match -> lastMatch = key to match }
    }

    private fun findMatching(
        query: String,
        bibles: List<BibleModel>,
        activeFilters: Set<BibleVersionFilterType>,
        pinnedVersionId: String?,
    ): BibleVersionMatch {
        val allowedIds = bibles
            .filter { bible -> isAllowed(bible, activeFilters) }
            .map { bible -> bible.version.id }
        val allowedIdSet = allowedIds.toSet()
        if (query.isBlank()) {
            return BibleVersionMatch(
                ids = allowedIdSet,
                correction = null,
            )
        }
        val typed = query.trim().toLowercaseWithoutAccents()
        val abbreviationIds = bibles
            .filter { bible ->
                bible.version.id
                    .toLowercaseWithoutAccents()
                    .contains(typed)
            }.map { bible -> bible.version.id }
        val names = bibles.associate { bible -> bible.version.id to bible.version.name }
        /*
         * Why: a tapped suggestion shows that version alone while the query is still its name. The pin lives in the
         * screen's filters, not in NameSearch, whose pin also keeps names ending with the tapped one ("1 João").
         */
        if (pinnedVersionId != null && names[pinnedVersionId] == query) {
            return BibleVersionMatch(
                ids = setOf(pinnedVersionId).intersect(allowedIdSet),
                correction = null,
            )
        }
        val result = nameSearch.search(
            query = query,
            names = names,
        )
        // Why: an abbreviation typed right beats a version whose name is only close to it.
        val correction = result.correction?.takeIf { abbreviationIds.isEmpty() }
        val matchingIds = if (result.correction != null && abbreviationIds.isNotEmpty()) {
            abbreviationIds.toSet()
        } else {
            result.ids + abbreviationIds
        }
        val shownIds = allowedIds.filter { id -> id in matchingIds }
        return BibleVersionMatch(
            ids = shownIds.toSet(),
            correction = buildSearchCorrection(
                correction = correction,
                typedQuery = query,
                names = names,
                shownIds = shownIds,
                isAllowed = allowedIdSet::contains,
            ),
        )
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
