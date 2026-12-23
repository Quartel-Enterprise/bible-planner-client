package com.quare.bibleplanner.core.chapterlistening.data.mapper

import com.quare.bibleplanner.core.chapterlistening.data.dto.ListeningAccountStatusDto
import com.quare.bibleplanner.core.chapterlistening.data.dto.ListeningAccountUnlockDto
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningAllowanceModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningDayStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningUnlockModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningUnlockSource
import com.quare.bibleplanner.core.daystudy.domain.mapper.BookIdWireNameMapper
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class ListeningAccountStatusMapperTest {
    private val mapper = ListeningAccountStatusMapper(BookIdWireNameMapper())
    private val genesisOne = ChapterLocationModel(
        bookId = BookId.GEN,
        chapterNumber = 1,
    )
    private val firstSamuelTwo = ChapterLocationModel(
        bookId = BookId.FIRST_SA,
        chapterNumber = 2,
    )
    private val genesisOnAccount = ListeningAccountUnlockDto(
        book = "GENESIS",
        chapter = 1,
        source = "free",
    )
    private val firstSamuelOnAccount = ListeningAccountUnlockDto(
        book = "FIRST_SAMUEL",
        chapter = 2,
        source = "rewarded",
    )
    private val unknownBookOnAccount = ListeningAccountUnlockDto(
        book = "TOBIT",
        chapter = 1,
        source = "free",
    )

    @Test
    fun `GIVEN a day with unlocks WHEN mapping the status THEN keeps what is left and the chapters unlocked`() {
        // Given
        val dto = createDto(
            rewardedDailyLimit = 3,
            unlocks = listOf(genesisOnAccount, firstSamuelOnAccount),
        )

        // When
        val status = mapper.mapStatus(dto)

        // Then
        assertEquals(
            ListeningDayStatusModel(
                isUnlimited = false,
                rewardedRemainingToday = 2,
                freeRemainingToday = 1,
                allowance = ListeningAllowanceModel(
                    hasRewardedUnlocks = true,
                    hasFreeUnlocks = true,
                ),
                unlockedChapters = setOf(genesisOne, firstSamuelTwo),
            ),
            status,
        )
    }

    @Test
    fun `GIVEN an unlimited account WHEN mapping the status THEN it is unlimited`() {
        // Given
        val dto = createDto(isUnlimited = true)

        // When
        val status = mapper.mapStatus(dto)

        // Then
        assertTrue(status.isUnlimited)
    }

    @Test
    fun `GIVEN rewarded unlocks switched off WHEN mapping the status THEN only the free ones exist`() {
        // Given
        val dto = createDto(rewardedDailyLimit = 0)

        // When
        val status = mapper.mapStatus(dto)

        // Then
        assertEquals(
            ListeningAllowanceModel(
                hasRewardedUnlocks = false,
                hasFreeUnlocks = true,
            ),
            status.allowance,
        )
    }

    @Test
    fun `GIVEN free unlocks switched off WHEN mapping the status THEN only the rewarded ones exist`() {
        // Given
        val dto = createDto(freeDailyLimit = 0)

        // When
        val status = mapper.mapStatus(dto)

        // Then
        assertEquals(
            ListeningAllowanceModel(
                hasRewardedUnlocks = true,
                hasFreeUnlocks = false,
            ),
            status.allowance,
        )
    }

    @Test
    fun `GIVEN a free and a rewarded chapter WHEN mapping the unlocks THEN both are known by the account`() {
        // Given
        val dto = createDto(unlocks = listOf(genesisOnAccount, firstSamuelOnAccount))

        // When
        val unlocks = mapper.mapUnlocks(dto)

        // Then
        assertEquals(
            listOf(
                ListeningUnlockModel(
                    chapter = genesisOne,
                    source = ListeningUnlockSource.FREE,
                    isKnownByAccount = true,
                ),
                ListeningUnlockModel(
                    chapter = firstSamuelTwo,
                    source = ListeningUnlockSource.REWARDED,
                    isKnownByAccount = true,
                ),
            ),
            unlocks,
        )
    }

    @Test
    fun `GIVEN a book this version does not know WHEN mapping THEN skips only that chapter`() {
        // Given
        val dto = createDto(unlocks = listOf(unknownBookOnAccount, genesisOnAccount))

        // When
        val status = mapper.mapStatus(dto)

        // Then
        assertEquals(setOf(genesisOne), status.unlockedChapters)
    }

    @Test
    fun `GIVEN a source this version does not know WHEN mapping the unlocks THEN keeps the chapter as a free one`() {
        // Given
        val dto = createDto(unlocks = listOf(genesisOnAccount.copy(source = "gift")))

        // When
        val unlocks = mapper.mapUnlocks(dto)

        // Then
        assertEquals(ListeningUnlockSource.FREE, unlocks.single().source)
    }

    private fun createDto(
        isUnlimited: Boolean = false,
        freeDailyLimit: Int = 1,
        rewardedDailyLimit: Int = 1,
        unlocks: List<ListeningAccountUnlockDto> = emptyList(),
    ): ListeningAccountStatusDto = ListeningAccountStatusDto(
        isUnlimited = isUnlimited,
        freeDailyLimit = freeDailyLimit,
        freeRemainingToday = 1,
        rewardedDailyLimit = rewardedDailyLimit,
        rewardedRemainingToday = 2,
        unlockedChapters = unlocks,
    )
}
