package com.quare.bibleplanner.feature.bibleversion.presentation.helper

import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import com.quare.bibleplanner.core.search.domain.usecase.impl.MatchNamesUseCase
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.bibleversion.fake.bibleModel
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionFilterType
import kotlin.test.Test
import kotlin.test.assertEquals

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

    @Test
    fun `GIVEN an empty query and no filter WHEN matching THEN keeps every version`() {
        // Given
        val query = ""

        // When
        val ids = matcher.findMatchingIds(
            query = query,
            bibles = bibles,
            activeFilters = emptySet(),
        )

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
        val ids = matcher.findMatchingIds(
            query = query,
            bibles = bibles,
            activeFilters = setOf(BibleVersionFilterType.ByLanguage(Language.SPANISH)),
        )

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
        val ids = matcher.findMatchingIds(
            query = query,
            bibles = bibles,
            activeFilters = emptySet(),
        )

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
        val ids = matcher.findMatchingIds(
            query = query,
            bibles = bibles,
            activeFilters = emptySet(),
        )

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
        val ids = matcher.findMatchingIds(
            query = query,
            bibles = bibles,
            activeFilters = emptySet(),
        )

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
        val ids = matcher.findMatchingIds(
            query = query,
            bibles = bibles,
            activeFilters = emptySet(),
        )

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
        val ids = matcher.findMatchingIds(
            query = query,
            bibles = bibles,
            activeFilters = emptySet(),
        )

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
        val ids = matcher.findMatchingIds(
            query = query,
            bibles = bibles,
            activeFilters = emptySet(),
        )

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
        val ids = matcher.findMatchingIds(
            query = query,
            bibles = bibles,
            activeFilters = emptySet(),
        )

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
        val ids = matcher.findMatchingIds(
            query = query,
            bibles = bibles,
            activeFilters = emptySet(),
        )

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
        val ids = matcher.findMatchingIds(
            query = query,
            bibles = bibles,
            activeFilters = emptySet(),
        )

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
        val ids = matcher.findMatchingIds(
            query = "Almeida 1819",
            bibles = listOf(hidden, shown),
            activeFilters = setOf(BibleVersionFilterType.Downloaded),
        )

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
        val ids = matcher.findMatchingIds(
            query = query,
            bibles = bibles,
            activeFilters = setOf(BibleVersionFilterType.ByLanguage(Language.PORTUGUESE_BRAZIL)),
        )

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
        val ids = matcher.findMatchingIds(
            query = "",
            bibles = bibles,
            activeFilters = activeFilters,
        )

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
        val ids = matcher.findMatchingIds(
            query = "",
            bibles = bibles,
            activeFilters = activeFilters,
        )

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
        val ids = matcher.findMatchingIds(
            query = "",
            bibles = bibles,
            activeFilters = activeFilters,
        )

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
        val ids = matcher.findMatchingIds(
            query = query,
            bibles = bibles,
            activeFilters = setOf(BibleVersionFilterType.Downloaded),
        )

        // Then
        assertEquals(
            expected = setOf("NIV"),
            actual = ids,
        )
    }
}
