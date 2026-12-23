package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningAccessModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningAvailabilityModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningBlockReason
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningPermissionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningAllowanceModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

internal class RequestChapterListeningUseCaseTest {
    private val genesisOne = ChapterLocationModel(
        bookId = BookId.GEN,
        chapterNumber = 1,
    )
    private lateinit var useCase: RequestChapterListeningUseCase
    private lateinit var freeUnlocks: MutableList<ChapterLocationModel>

    @Test
    fun `GIVEN a free chapter left today WHEN requesting THEN allows it and spends the chapter`() = runTest {
        // Given
        prepareScenario(
            access = createUnlockAvailable(
                rewardedRemainingToday = 1,
                isFreeUnlockAvailable = true,
            ),
        )

        // When
        val permission = useCase(genesisOne)

        // Then
        assertEquals(ChapterListeningPermissionModel.Allowed, permission)
        assertEquals(listOf(genesisOne), freeUnlocks)
    }

    @Test
    fun `GIVEN an open chapter WHEN requesting THEN allows it without spending anything`() = runTest {
        // Given
        prepareScenario(access = ChapterListeningAccessModel.Open)

        // When
        val permission = useCase(genesisOne)

        // Then
        assertEquals(ChapterListeningPermissionModel.Allowed, permission)
        assertTrue(freeUnlocks.isEmpty())
    }

    @Test
    fun `GIVEN a signed-out person WHEN requesting THEN blocks it until they sign in`() = runTest {
        // Given
        prepareScenario(access = ChapterListeningAccessModel.LoginRequired)

        // When
        val permission = useCase(genesisOne)

        // Then
        assertBlocked(
            reason = ChapterListeningBlockReason.NOT_SIGNED_IN,
            permission = permission,
        )
    }

    @Test
    fun `GIVEN nothing left today WHEN requesting THEN blocks it for the daily limit`() = runTest {
        // Given
        prepareScenario(access = ChapterListeningAccessModel.LimitReached(createAllowance(hasFreeUnlocks = true)))

        // When
        val permission = useCase(genesisOne)

        // Then
        assertBlocked(
            reason = ChapterListeningBlockReason.DAILY_LIMIT_REACHED,
            permission = permission,
        )
    }

    @Test
    fun `GIVEN only a rewarded video could unlock it WHEN requesting THEN blocks it for the daily limit`() = runTest {
        // Given
        prepareScenario(
            access = createUnlockAvailable(
                rewardedRemainingToday = 2,
                isFreeUnlockAvailable = false,
            ),
        )

        // When
        val permission = useCase(genesisOne)

        // Then
        assertBlocked(
            reason = ChapterListeningBlockReason.DAILY_LIMIT_REACHED,
            permission = permission,
        )
    }

    @Test
    fun `GIVEN free chapters switched off WHEN requesting THEN leaves listening to Pro`() = runTest {
        // Given
        prepareScenario(access = ChapterListeningAccessModel.LimitReached(createAllowance(hasFreeUnlocks = false)))

        // When
        val permission = useCase(genesisOne)

        // Then
        assertBlocked(
            reason = ChapterListeningBlockReason.PRO_ONLY,
            permission = permission,
        )
    }

    @Test
    fun `GIVEN a version without narration WHEN requesting THEN blocks it and keeps the free chapter`() = runTest {
        // Given
        prepareScenario(availability = flowOf(ChapterListeningAvailabilityModel.VERSION_NOT_ENABLED))

        // When
        val permission = useCase(genesisOne)

        // Then
        assertBlocked(
            reason = ChapterListeningBlockReason.VERSION_NOT_ENABLED,
            permission = permission,
        )
    }

    @Test
    fun `GIVEN narration switched off for everyone WHEN requesting THEN blocks it and keeps the free chapter`() =
        runTest {
            // Given
            prepareScenario(availability = flowOf(ChapterListeningAvailabilityModel.SWITCHED_OFF))

            // When
            val permission = useCase(genesisOne)

            // Then
            assertBlocked(
                reason = ChapterListeningBlockReason.NARRATION_SWITCHED_OFF,
                permission = permission,
            )
        }

    @Test
    fun `GIVEN a version without narration WHEN a signed-out person requests THEN blames the version first`() =
        runTest {
            // Given
            prepareScenario(
                availability = flowOf(ChapterListeningAvailabilityModel.VERSION_NOT_ENABLED),
                access = ChapterListeningAccessModel.LoginRequired,
            )

            // When
            val permission = useCase(genesisOne)

            // Then
            assertBlocked(
                reason = ChapterListeningBlockReason.VERSION_NOT_ENABLED,
                permission = permission,
            )
        }

    @Test
    fun `GIVEN the availability check fails WHEN requesting THEN leaves the answer to the access`() = runTest {
        // Given
        prepareScenario(
            availability = flow { error("Remote Config unavailable") },
            access = ChapterListeningAccessModel.LoginRequired,
        )

        // When
        val permission = useCase(genesisOne)

        // Then
        assertBlocked(
            reason = ChapterListeningBlockReason.NOT_SIGNED_IN,
            permission = permission,
        )
    }

    @Test
    fun `GIVEN the request was cancelled WHEN checking the availability THEN lets it through and spends nothing`() =
        runTest {
            // Given
            prepareScenario(availability = flow { throw CancellationException("cancelled") })

            // When
            val result = runCatching { useCase(genesisOne) }

            // Then
            assertIs<CancellationException>(result.exceptionOrNull())
            assertTrue(freeUnlocks.isEmpty())
        }

    private fun assertBlocked(
        reason: ChapterListeningBlockReason,
        permission: ChapterListeningPermissionModel,
    ) {
        assertEquals(ChapterListeningPermissionModel.Blocked(reason), permission)
        assertTrue(freeUnlocks.isEmpty())
    }

    private fun createUnlockAvailable(
        rewardedRemainingToday: Int,
        isFreeUnlockAvailable: Boolean,
    ): ChapterListeningAccessModel = ChapterListeningAccessModel.UnlockAvailable(
        rewardedRemainingToday = rewardedRemainingToday,
        isFreeUnlockAvailable = isFreeUnlockAvailable,
        allowance = createAllowance(hasFreeUnlocks = true),
    )

    private fun createAllowance(hasFreeUnlocks: Boolean): ListeningAllowanceModel = ListeningAllowanceModel(
        hasRewardedUnlocks = true,
        hasFreeUnlocks = hasFreeUnlocks,
    )

    private fun prepareScenario(
        availability: Flow<ChapterListeningAvailabilityModel> = flowOf(ChapterListeningAvailabilityModel.AVAILABLE),
        access: ChapterListeningAccessModel = createUnlockAvailable(
            rewardedRemainingToday = 0,
            isFreeUnlockAvailable = true,
        ),
    ) {
        freeUnlocks = mutableListOf()
        useCase = RequestChapterListeningUseCase(
            observeChapterListeningAvailability = { availability },
            getChapterListeningAccess = { access },
            unlockFreeChapterListening = { chapter -> freeUnlocks += chapter },
        )
    }
}
