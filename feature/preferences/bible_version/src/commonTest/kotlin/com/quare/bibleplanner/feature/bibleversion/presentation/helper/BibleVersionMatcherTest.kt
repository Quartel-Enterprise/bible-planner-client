package com.quare.bibleplanner.feature.bibleversion.presentation.helper

import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import com.quare.bibleplanner.core.search.domain.model.NameMatchCorrection
import com.quare.bibleplanner.core.search.domain.model.NameMatchResult
import com.quare.bibleplanner.core.search.domain.usecase.MatchNames
import com.quare.bibleplanner.core.search.domain.usecase.impl.MatchNamesUseCase
import com.quare.bibleplanner.core.search.presentation.model.SearchCorrectionModel
import com.quare.bibleplanner.core.search.presentation.model.SearchSuggestionModel
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.bibleversion.fake.bibleModel
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionFilterType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class BibleVersionMatcherTest {
    private val matcher = BibleVersionMatcher(MatchNamesUseCase())
    private val ara = bibleModel(
        id = "ARA",
        name = "Almeida Revista e Atualizada",
    )
    private val nvi = bibleModel(
        id = "NVI",
        name = "Nova Versão Internacional",
        downloadStatus = DownloadStatusModel.InProgress.Downloading(progress = 0.4f),
    )
    private val naa = bibleModel(
        id = "NAA",
        name = "Nova Almeida Atualizada",
        hasPendingUpdate = true,
    )
    private val niv = bibleModel(
        id = "NIV",
        language = Language.ENGLISH,
        name = "New International Version",
    )
    private val kjv = bibleModel(
        id = "KJV",
        language = Language.ENGLISH,
        name = "King James Version",
        downloadStatus = DownloadStatusModel.NotStarted,
    )
    private val rvr = bibleModel(
        id = "RVR",
        language = Language.SPANISH,
        name = "Reina Valera",
        downloadStatus = DownloadStatusModel.InProgress.Paused(progress = 0.5f),
    )
    private val bibles = listOf(ara, nvi, naa, niv, kjv, rvr)
    private val almeida = bibleModel(
        id = "ALM",
        name = "Almeida",
    )

    @Test
    fun `GIVEN an empty query and no filter WHEN matching THEN keeps every version`() {
        // Given
        val query = ""

        // When
        val ids = matcher
            .findMatch(
                query = query,
                bibles = bibles,
                activeFilters = emptySet(),
                pinnedVersionId = null,
            ).ids

        // Then
        assertEquals(
            expected = setOf("ARA", "NVI", "NAA", "NIV", "KJV", "RVR"),
            actual = ids,
        )
    }

    @Test
    fun `GIVEN a blank query and a language filter WHEN matching THEN keeps every version of that language`() {
        // Given
        val query = "   "

        // When
        val ids = matcher
            .findMatch(
                query = query,
                bibles = bibles,
                activeFilters = setOf(BibleVersionFilterType.ByLanguage(Language.SPANISH)),
                pinnedVersionId = null,
            ).ids

        // Then
        assertEquals(
            expected = setOf("RVR"),
            actual = ids,
        )
    }

    @Test
    fun `GIVEN part of a name without its accent WHEN matching THEN finds the version with that name`() {
        // Given
        val query = "versao"

        // When
        val ids = matcher
            .findMatch(
                query = query,
                bibles = bibles,
                activeFilters = emptySet(),
                pinnedVersionId = null,
            ).ids

        // Then
        assertEquals(
            expected = setOf("NVI"),
            actual = ids,
        )
    }

    @Test
    fun `GIVEN part of a name in upper case WHEN matching THEN finds the version with that name`() {
        // Given
        val query = "KING"

        // When
        val ids = matcher
            .findMatch(
                query = query,
                bibles = bibles,
                activeFilters = emptySet(),
                pinnedVersionId = null,
            ).ids

        // Then
        assertEquals(
            expected = setOf("KJV"),
            actual = ids,
        )
    }

    @Test
    fun `GIVEN text that several names contain WHEN matching THEN finds every version whose name contains it`() {
        // Given
        val query = "version"

        // When
        val ids = matcher
            .findMatch(
                query = query,
                bibles = bibles,
                activeFilters = emptySet(),
                pinnedVersionId = null,
            ).ids

        // Then
        assertEquals(
            expected = setOf("NIV", "KJV"),
            actual = ids,
        )
    }

    @Test
    fun `GIVEN a name with a typo WHEN matching THEN finds the version with the closest name`() {
        // Given
        val query = "Reina Balera"

        // When
        val ids = matcher
            .findMatch(
                query = query,
                bibles = bibles,
                activeFilters = emptySet(),
                pinnedVersionId = null,
            ).ids

        // Then
        assertEquals(
            expected = setOf("RVR"),
            actual = ids,
        )
    }

    @Test
    fun `GIVEN an abbreviation in lower case WHEN matching THEN finds the version with that abbreviation`() {
        // Given
        val query = "nvi"

        // When
        val ids = matcher
            .findMatch(
                query = query,
                bibles = bibles,
                activeFilters = emptySet(),
                pinnedVersionId = null,
            ).ids

        // Then
        assertEquals(
            expected = setOf("NVI"),
            actual = ids,
        )
    }

    @Test
    fun `GIVEN an abbreviation with an accent and spaces around WHEN matching THEN finds the version`() {
        // Given
        val query = "  Nví "

        // When
        val ids = matcher
            .findMatch(
                query = query,
                bibles = bibles,
                activeFilters = emptySet(),
                pinnedVersionId = null,
            ).ids

        // Then
        assertEquals(
            expected = setOf("NVI"),
            actual = ids,
        )
    }

    @Test
    fun `GIVEN an abbreviation with a wrong letter WHEN matching THEN finds nothing`() {
        // Given
        val query = "NVX"

        // When
        val ids = matcher
            .findMatch(
                query = query,
                bibles = bibles,
                activeFilters = emptySet(),
                pinnedVersionId = null,
            ).ids

        // Then
        assertEquals(
            expected = emptySet(),
            actual = ids,
        )
    }

    @Test
    fun `GIVEN text in some names and in an abbreviation WHEN matching THEN finds the versions of both`() {
        // Given
        val query = "na"

        // When
        val ids = matcher
            .findMatch(
                query = query,
                bibles = bibles,
                activeFilters = emptySet(),
                pinnedVersionId = null,
            ).ids

        // Then
        assertEquals(
            expected = setOf("NVI", "NIV", "RVR", "NAA"),
            actual = ids,
        )
    }

    @Test
    fun `GIVEN an abbreviation that is also a typo of a name WHEN matching THEN finds only the abbreviation`() {
        // Given
        val query = "niv"

        // When
        val ids = matcher
            .findMatch(
                query = query,
                bibles = bibles,
                activeFilters = emptySet(),
                pinnedVersionId = null,
            ).ids

        // Then
        assertEquals(
            expected = setOf("NIV"),
            actual = ids,
        )
    }

    @Test
    fun `GIVEN the exact name of a version the filters hide WHEN matching THEN finds nothing`() {
        // Given
        val hidden = bibleModel(
            id = "A19",
            name = "Almeida 1819",
            downloadStatus = DownloadStatusModel.NotStarted,
        )
        val shown = bibleModel(
            id = "A48",
            name = "Almeida 1848",
        )

        // When
        val ids = matcher
            .findMatch(
                query = "Almeida 1819",
                bibles = listOf(hidden, shown),
                activeFilters = setOf(BibleVersionFilterType.Downloaded),
                pinnedVersionId = null,
            ).ids

        // Then
        assertEquals(
            expected = emptySet(),
            actual = ids,
        )
    }

    @Test
    fun `GIVEN the abbreviation of a version the language filter hides WHEN matching THEN finds nothing`() {
        // Given
        val query = "niv"

        // When
        val ids = matcher
            .findMatch(
                query = query,
                bibles = bibles,
                activeFilters = setOf(BibleVersionFilterType.ByLanguage(Language.PORTUGUESE_BRAZIL)),
                pinnedVersionId = null,
            ).ids

        // Then
        assertEquals(
            expected = emptySet(),
            actual = ids,
        )
    }

    @Test
    fun `GIVEN the downloaded filter WHEN matching THEN keeps the downloaded versions even with a pending update`() {
        // Given
        val activeFilters = setOf<BibleVersionFilterType>(BibleVersionFilterType.Downloaded)

        // When
        val ids = matcher
            .findMatch(
                query = "",
                bibles = bibles,
                activeFilters = activeFilters,
                pinnedVersionId = null,
            ).ids

        // Then
        assertEquals(
            expected = setOf("ARA", "NAA", "NIV"),
            actual = ids,
        )
    }

    @Test
    fun `GIVEN a language filter WHEN matching THEN keeps only the versions of that language`() {
        // Given
        val activeFilters = setOf(BibleVersionFilterType.ByLanguage(Language.ENGLISH))

        // When
        val ids = matcher
            .findMatch(
                query = "",
                bibles = bibles,
                activeFilters = activeFilters,
                pinnedVersionId = null,
            ).ids

        // Then
        assertEquals(
            expected = setOf("NIV", "KJV"),
            actual = ids,
        )
    }

    @Test
    fun `GIVEN downloaded and a language filter WHEN matching THEN keeps the downloaded versions of that language`() {
        // Given
        val activeFilters = setOf(
            BibleVersionFilterType.Downloaded,
            BibleVersionFilterType.ByLanguage(Language.ENGLISH),
        )

        // When
        val ids = matcher
            .findMatch(
                query = "",
                bibles = bibles,
                activeFilters = activeFilters,
                pinnedVersionId = null,
            ).ids

        // Then
        assertEquals(
            expected = setOf("NIV"),
            actual = ids,
        )
    }

    @Test
    fun `GIVEN a query and the downloaded filter WHEN matching THEN keeps the matching versions that are downloaded`() {
        // Given
        val query = "version"

        // When
        val ids = matcher
            .findMatch(
                query = query,
                bibles = bibles,
                activeFilters = setOf(BibleVersionFilterType.Downloaded),
                pinnedVersionId = null,
            ).ids

        // Then
        assertEquals(
            expected = setOf("NIV"),
            actual = ids,
        )
    }

    @Test
    fun `GIVEN a search WHEN only a download progress changes THEN reuses the last match`() {
        // Given
        val countingMatcher = BibleVersionMatcher(countingMatchNames)
        countingMatcher.findMatch(
            query = "nova",
            bibles = bibles,
            activeFilters = emptySet(),
            pinnedVersionId = null,
        )
        val progressed = bibles.map { bible ->
            if (bible == nvi) bible.copy(downloadStatus = DownloadStatusModel.InProgress.Downloading(0.6f)) else bible
        }

        // When
        val ids = countingMatcher
            .findMatch(
                query = "nova",
                bibles = progressed,
                activeFilters = emptySet(),
                pinnedVersionId = null,
            ).ids

        // Then
        assertEquals(
            expected = setOf("NVI", "NAA"),
            actual = ids,
        )
        assertEquals(
            expected = 1,
            actual = matchCount,
        )
    }

    @Test
    fun `GIVEN the downloaded filter WHEN a download completes THEN matches again and shows it`() {
        // Given
        matcher
            .findMatch(
                query = "",
                bibles = bibles,
                activeFilters = setOf(BibleVersionFilterType.Downloaded),
                pinnedVersionId = null,
            ).ids
        val completed = bibles.map { bible ->
            if (bible == nvi) bible.copy(downloadStatus = DownloadStatusModel.Downloaded) else bible
        }

        // When
        val ids = matcher
            .findMatch(
                query = "",
                bibles = completed,
                activeFilters = setOf(BibleVersionFilterType.Downloaded),
                pinnedVersionId = null,
            ).ids

        // Then
        assertEquals(
            expected = setOf("ARA", "NVI", "NAA", "NIV"),
            actual = ids,
        )
    }

    @Test
    fun `GIVEN a blank query WHEN matching THEN has no correction`() {
        // Given
        val query = "  "

        // When
        val correction = matcher
            .findMatch(
                query = query,
                bibles = bibles,
                activeFilters = emptySet(),
                pinnedVersionId = null,
            ).correction

        // Then
        assertNull(correction)
    }

    @Test
    fun `GIVEN part of a name typed right WHEN matching THEN has no correction`() {
        // Given
        val query = "nova"

        // When
        val match = matcher.findMatch(
            query = query,
            bibles = bibles,
            activeFilters = emptySet(),
            pinnedVersionId = null,
        )

        // Then
        assertEquals(
            expected = BibleVersionMatch(
                ids = setOf("NVI", "NAA"),
                correction = null,
            ),
            actual = match,
        )
    }

    @Test
    fun `GIVEN an abbreviation typed right WHEN matching THEN has no correction`() {
        // Given
        val query = "NVI"

        // When
        val match = matcher.findMatch(
            query = query,
            bibles = bibles,
            activeFilters = emptySet(),
            pinnedVersionId = null,
        )

        // Then
        assertEquals(
            expected = BibleVersionMatch(
                ids = setOf("NVI"),
                correction = null,
            ),
            actual = match,
        )
    }

    @Test
    fun `GIVEN a name with a typo and spaces around WHEN matching THEN corrects it to the closest name`() {
        // Given
        val query = "  Reina Balera "

        // When
        val correction = matcher
            .findMatch(
                query = query,
                bibles = bibles,
                activeFilters = emptySet(),
                pinnedVersionId = null,
            ).correction

        // Then
        assertEquals(
            expected = SearchCorrectionModel(
                shownName = "Reina Valera",
                typedQuery = "Reina Balera",
                suggestions = emptyList(),
            ),
            actual = correction,
        )
    }

    @Test
    fun `GIVEN an abbreviation that is also a typo of a name WHEN matching THEN has no correction`() {
        // Given
        val query = "niv"

        // When
        val correction = matcher
            .findMatch(
                query = query,
                bibles = bibles,
                activeFilters = emptySet(),
                pinnedVersionId = null,
            ).correction

        // Then
        assertNull(correction)
    }

    @Test
    fun `GIVEN more than three names just as close WHEN matching THEN suggests the first three of them`() {
        // Given
        val correctingMatcher = BibleVersionMatcher(
            FixedMatchNames(
                ids = listOf("NAA"),
                correction = NameMatchCorrection(
                    id = "NAA",
                    alternatives = listOf("ARA", "NVI", "NIV", "KJV"),
                ),
            ),
        )

        // When
        val match = correctingMatcher.findMatch(
            query = UNMATCHED_QUERY,
            bibles = bibles,
            activeFilters = emptySet(),
            pinnedVersionId = null,
        )

        // Then
        assertEquals(
            expected = BibleVersionMatch(
                ids = setOf("NAA"),
                correction = SearchCorrectionModel(
                    shownName = "Nova Almeida Atualizada",
                    typedQuery = UNMATCHED_QUERY,
                    suggestions = listOf(
                        SearchSuggestionModel(
                            id = "ARA",
                            name = "Almeida Revista e Atualizada",
                        ),
                        SearchSuggestionModel(
                            id = "NVI",
                            name = "Nova Versão Internacional",
                        ),
                        SearchSuggestionModel(
                            id = "NIV",
                            name = "New International Version",
                        ),
                    ),
                ),
            ),
            actual = match,
        )
    }

    @Test
    fun `GIVEN names just as close that the filters hide WHEN matching THEN leaves them out of the suggestions`() {
        // Given
        val correctingMatcher = BibleVersionMatcher(
            FixedMatchNames(
                ids = listOf("NAA"),
                correction = NameMatchCorrection(
                    id = "NAA",
                    alternatives = listOf("ARA", "NVI", "KJV", "RVR", "NIV"),
                ),
            ),
        )

        // When
        val suggestions = correctingMatcher
            .findMatch(
                query = UNMATCHED_QUERY,
                bibles = bibles,
                activeFilters = setOf(BibleVersionFilterType.Downloaded),
                pinnedVersionId = null,
            ).correction
            ?.suggestions

        // Then
        assertEquals(
            expected = listOf("ARA", "NIV"),
            actual = suggestions?.map(SearchSuggestionModel<String>::id),
        )
    }

    @Test
    fun `GIVEN a corrected version the filters hide WHEN matching THEN finds nothing and has no correction`() {
        // Given
        val correctingMatcher = BibleVersionMatcher(
            FixedMatchNames(
                ids = listOf("KJV"),
                correction = NameMatchCorrection(
                    id = "KJV",
                    alternatives = listOf("ARA"),
                ),
            ),
        )

        // When
        val match = correctingMatcher.findMatch(
            query = UNMATCHED_QUERY,
            bibles = bibles,
            activeFilters = setOf(BibleVersionFilterType.Downloaded),
            pinnedVersionId = null,
        )

        // Then
        assertEquals(
            expected = BibleVersionMatch(
                ids = emptySet(),
                correction = null,
            ),
            actual = match,
        )
    }

    @Test
    fun `GIVEN the closest version hidden and another corrected one shown WHEN matching THEN names the shown one`() {
        // Given
        val correctingMatcher = BibleVersionMatcher(
            FixedMatchNames(
                ids = listOf("KJV", "NIV"),
                correction = NameMatchCorrection(
                    id = "KJV",
                    alternatives = emptyList(),
                ),
            ),
        )

        // When
        val match = correctingMatcher.findMatch(
            query = UNMATCHED_QUERY,
            bibles = bibles,
            activeFilters = setOf(BibleVersionFilterType.Downloaded),
            pinnedVersionId = null,
        )

        // Then
        assertEquals(
            expected = BibleVersionMatch(
                ids = setOf("NIV"),
                correction = SearchCorrectionModel(
                    shownName = "New International Version",
                    typedQuery = UNMATCHED_QUERY,
                    suggestions = emptyList(),
                ),
            ),
            actual = match,
        )
    }

    @Test
    fun `GIVEN a pinned version and its name as the query WHEN matching THEN finds that version alone`() {
        // Given
        val pinnedVersionId = "ALM"

        // When
        val match = matcher.findMatch(
            query = "Almeida",
            bibles = listOf(almeida, ara),
            activeFilters = emptySet(),
            pinnedVersionId = pinnedVersionId,
        )

        // Then
        assertEquals(
            expected = BibleVersionMatch(
                ids = setOf("ALM"),
                correction = null,
            ),
            actual = match,
        )
    }

    @Test
    fun `GIVEN a pinned version whose name ends another one WHEN matching THEN finds the pinned version alone`() {
        // Given
        val kingJames = bibleModel(
            id = "KJV",
            language = Language.ENGLISH,
            name = "King James Version",
        )
        val newKingJames = bibleModel(
            id = "NKJV",
            language = Language.ENGLISH,
            name = "New King James Version",
        )

        // When
        val ids = matcher
            .findMatch(
                query = "King James Version",
                bibles = listOf(kingJames, newKingJames),
                activeFilters = emptySet(),
                pinnedVersionId = "KJV",
            ).ids

        // Then
        assertEquals(
            expected = setOf("KJV"),
            actual = ids,
        )
    }

    @Test
    fun `GIVEN a pinned version and other text as the query WHEN matching THEN finds every name containing it`() {
        // Given
        val pinnedVersionId = "ALM"

        // When
        val ids = matcher
            .findMatch(
                query = "almeida",
                bibles = listOf(almeida, ara),
                activeFilters = emptySet(),
                pinnedVersionId = pinnedVersionId,
            ).ids

        // Then
        assertEquals(
            expected = setOf("ALM", "ARA"),
            actual = ids,
        )
    }

    @Test
    fun `GIVEN a match without a pin WHEN pinning a version with the same query THEN matches again`() {
        // Given
        matcher.findMatch(
            query = "Almeida",
            bibles = listOf(almeida, ara),
            activeFilters = emptySet(),
            pinnedVersionId = null,
        )

        // When
        val ids = matcher
            .findMatch(
                query = "Almeida",
                bibles = listOf(almeida, ara),
                activeFilters = emptySet(),
                pinnedVersionId = "ALM",
            ).ids

        // Then
        assertEquals(
            expected = setOf("ALM"),
            actual = ids,
        )
    }

    @Test
    fun `GIVEN a corrected search WHEN only a download progress changes THEN keeps the correction`() {
        // Given
        val countingMatcher = BibleVersionMatcher(countingMatchNames)
        val first = countingMatcher.findMatch(
            query = "Reina Balera",
            bibles = bibles,
            activeFilters = emptySet(),
            pinnedVersionId = null,
        )
        val progressed = bibles.map { bible ->
            if (bible == nvi) bible.copy(downloadStatus = DownloadStatusModel.InProgress.Downloading(0.6f)) else bible
        }

        // When
        val match = countingMatcher.findMatch(
            query = "Reina Balera",
            bibles = progressed,
            activeFilters = emptySet(),
            pinnedVersionId = null,
        )

        // Then
        assertEquals(
            expected = first,
            actual = match,
        )
        assertEquals(
            expected = 1,
            actual = matchCount,
        )
    }

    private var matchCount = 0

    private val countingMatchNames = object : MatchNames {
        private val delegate = MatchNamesUseCase()

        override fun <K : Any> invoke(
            query: String,
            names: Map<K, String>,
        ): NameMatchResult<K> {
            matchCount++
            return delegate(
                query = query,
                names = names,
            )
        }
    }

    private companion object {
        const val UNMATCHED_QUERY = "qwxz"
    }
}

private class FixedMatchNames(
    private val ids: List<String>,
    private val correction: NameMatchCorrection<String>,
) : MatchNames {
    @Suppress("UNCHECKED_CAST")
    override fun <K : Any> invoke(
        query: String,
        names: Map<K, String>,
    ): NameMatchResult<K> = NameMatchResult(
        ids = ids,
        correction = correction,
        searchedText = query,
    ) as NameMatchResult<K>
}
