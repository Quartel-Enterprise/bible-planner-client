package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningAccessModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningAllowanceModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningDayStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningUnlockSource
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.remoteconfig.domain.usecase.base.GetIntRemoteConfig
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

internal class GetChapterListeningAccessUseCaseTest {
    private val genesisOne = ChapterLocationModel(
        bookId = BookId.GEN,
        chapterNumber = 1,
    )
    private val genesisTwo = ChapterLocationModel(
        bookId = BookId.GEN,
        chapterNumber = 2,
    )
    private val genesisThree = ChapterLocationModel(
        bookId = BookId.GEN,
        chapterNumber = 3,
    )
    private lateinit var useCase: GetChapterListeningAccessUseCase
    private lateinit var unlockRepository: FakeChapterListeningUnlockRepository

    @Test
    fun `GIVEN a signed-out user WHEN asking for a chapter THEN asks to sign in first`() = runTest {
        // Given
        prepareScenario(
            isOpenOnDevice = true,
            isSignedIn = false,
        )

        // When
        val access = useCase(genesisOne)

        // Then
        assertEquals(ChapterListeningAccessModel.LoginRequired, access)
    }

    @Test
    fun `GIVEN a free user with the daily unlock left WHEN asking THEN offers the unlock`() = runTest {
        // Given
        prepareScenario()

        // When
        val access = useCase(genesisOne)

        // Then
        assertEquals(
            ChapterListeningAccessModel.UnlockAvailable(
                rewardedRemainingToday = 1,
                isFreeUnlockAvailable = true,
                allowance = ListeningAllowanceModel(
                    hasRewardedUnlocks = true,
                    hasFreeUnlocks = true,
                ),
            ),
            access,
        )
    }

    @Test
    fun `GIVEN the free chapter and the video of the day used WHEN asking for another THEN the limit is reached`() =
        runTest {
            // Given
            prepareScenario()
            unlockRepository.addUnlock(
                chapter = genesisOne,
                source = ListeningUnlockSource.FREE,
            )
            unlockRepository.addUnlock(
                chapter = genesisThree,
                source = ListeningUnlockSource.REWARDED,
            )

            // When
            val access = useCase(genesisTwo)

            // Then
            assertEquals(
                ChapterListeningAccessModel.LimitReached(
                    ListeningAllowanceModel(
                        hasRewardedUnlocks = true,
                        hasFreeUnlocks = true,
                    ),
                ),
                access,
            )
        }

    @Test
    fun `GIVEN a higher remote limit WHEN asking after one video THEN offers the other videos and the free chapter`() =
        runTest {
            // Given
            prepareScenario(
                dailyLimit = 3,
            )
            unlockRepository.addUnlock(
                chapter = genesisOne,
                source = ListeningUnlockSource.REWARDED,
            )

            // When
            val access = useCase(genesisTwo)

            // Then
            assertEquals(
                ChapterListeningAccessModel.UnlockAvailable(
                    rewardedRemainingToday = 2,
                    isFreeUnlockAvailable = true,
                    allowance = ListeningAllowanceModel(
                        hasRewardedUnlocks = true,
                        hasFreeUnlocks = true,
                    ),
                ),
                access,
            )
        }

    @Test
    fun `GIVEN rewarded unlocks switched off remotely WHEN asking THEN still offers the free chapter of the day`() =
        runTest {
            // Given
            prepareScenario(
                dailyLimit = 0,
            )

            // When
            val access = useCase(genesisOne)

            // Then
            assertEquals(
                ChapterListeningAccessModel.UnlockAvailable(
                    rewardedRemainingToday = 0,
                    isFreeUnlockAvailable = true,
                    allowance = ListeningAllowanceModel(
                        hasRewardedUnlocks = false,
                        hasFreeUnlocks = true,
                    ),
                ),
                access,
            )
        }

    @Test
    fun `GIVEN both daily limits switched off remotely WHEN asking THEN the limit is reached`() = runTest {
        // Given
        prepareScenario(
            dailyLimit = 0,
            freeDailyLimit = 0,
        )

        // When
        val access = useCase(genesisOne)

        // Then
        assertEquals(
            ChapterListeningAccessModel.LimitReached(
                ListeningAllowanceModel(
                    hasRewardedUnlocks = false,
                    hasFreeUnlocks = false,
                ),
            ),
            access,
        )
    }

    @Test
    fun `GIVEN a higher free limit WHEN asking after one unlock THEN still offers a free chapter`() = runTest {
        // Given
        prepareScenario(
            freeDailyLimit = 2,
        )
        unlockRepository.addUnlock(
            chapter = genesisOne,
            source = ListeningUnlockSource.FREE,
        )

        // When
        val access = useCase(genesisTwo)

        // Then
        assertEquals(
            ChapterListeningAccessModel.UnlockAvailable(
                rewardedRemainingToday = 1,
                isFreeUnlockAvailable = true,
                allowance = ListeningAllowanceModel(
                    hasRewardedUnlocks = true,
                    hasFreeUnlocks = true,
                ),
            ),
            access,
        )
    }

    @Test
    fun `GIVEN the access check fails WHEN asking THEN lets the person listen`() = runTest {
        // Given
        prepareScenario(
            isDeviceCheckFailing = true,
        )

        // When
        val access = useCase(genesisOne)

        // Then
        assertEquals(ChapterListeningAccessModel.Open, access)
    }

    @Test
    fun `GIVEN a chapter open on this device WHEN asking for it THEN opens it without asking the server`() = runTest {
        // Given
        prepareScenario(
            isOpenOnDevice = true,
            accountStatus = createStatus(),
        )

        // When
        val access = useCase(genesisOne)

        // Then
        assertEquals(ChapterListeningAccessModel.Open, access)
        assertEquals(0, unlockRepository.statusRequestCount)
    }

    @Test
    fun `GIVEN an account the server says is unlimited WHEN asking for a chapter THEN it is open`() = runTest {
        // Given
        prepareScenario(
            accountStatus = createStatus(isUnlimited = true),
        )

        // When
        val access = useCase(genesisOne)

        // Then
        assertEquals(ChapterListeningAccessModel.Open, access)
    }

    @Test
    fun `GIVEN a chapter unlocked on another device WHEN asking for it with nothing left THEN it is open`() = runTest {
        // Given
        prepareScenario(
            accountStatus = createStatus(unlockedChapters = setOf(genesisOne)),
        )

        // When
        val access = useCase(genesisOne)

        // Then
        assertEquals(ChapterListeningAccessModel.Open, access)
    }

    @Test
    fun `GIVEN the free chapter spent on another device WHEN asking for another THEN offers only the videos left`() =
        runTest {
            // Given
            prepareScenario(
                accountStatus = createStatus(
                    rewardedRemainingToday = 2,
                    unlockedChapters = setOf(genesisOne),
                ),
            )

            // When
            val access = useCase(genesisTwo)

            // Then
            assertEquals(
                ChapterListeningAccessModel.UnlockAvailable(
                    rewardedRemainingToday = 2,
                    isFreeUnlockAvailable = false,
                    allowance = ListeningAllowanceModel(
                        hasRewardedUnlocks = true,
                        hasFreeUnlocks = true,
                    ),
                ),
                access,
            )
        }

    @Test
    fun `GIVEN nothing left on the server WHEN this device counts some left THEN the limit is reached`() = runTest {
        // Given
        prepareScenario(
            dailyLimit = 5,
            freeDailyLimit = 5,
            accountStatus = createStatus(hasRewardedUnlocks = false),
        )

        // When
        val access = useCase(genesisOne)

        // Then
        assertEquals(
            ChapterListeningAccessModel.LimitReached(
                ListeningAllowanceModel(
                    hasRewardedUnlocks = false,
                    hasFreeUnlocks = true,
                ),
            ),
            access,
        )
    }

    @Test
    fun `GIVEN a free chapter left on the server WHEN this device counts none left THEN offers the server one`() =
        runTest {
            // Given
            prepareScenario(
                dailyLimit = 0,
                freeDailyLimit = 1,
                accountStatus = createStatus(
                    freeRemainingToday = 1,
                    hasRewardedUnlocks = false,
                ),
            )
            unlockRepository.addUnlock(
                chapter = genesisOne,
                source = ListeningUnlockSource.FREE,
            )

            // When
            val access = useCase(genesisTwo)

            // Then
            assertEquals(
                ChapterListeningAccessModel.UnlockAvailable(
                    rewardedRemainingToday = 0,
                    isFreeUnlockAvailable = true,
                    allowance = ListeningAllowanceModel(
                        hasRewardedUnlocks = false,
                        hasFreeUnlocks = true,
                    ),
                ),
                access,
            )
        }

    @Test
    fun `GIVEN no server answer and the free chapter used here WHEN asking for another THEN still offers the video`() =
        runTest {
            // Given
            prepareScenario()
            unlockRepository.addUnlock(
                chapter = genesisOne,
                source = ListeningUnlockSource.FREE,
            )

            // When
            val access = useCase(genesisTwo)

            // Then
            assertEquals(
                ChapterListeningAccessModel.UnlockAvailable(
                    rewardedRemainingToday = 1,
                    isFreeUnlockAvailable = false,
                    allowance = ListeningAllowanceModel(
                        hasRewardedUnlocks = true,
                        hasFreeUnlocks = true,
                    ),
                ),
                access,
            )
        }

    @Test
    fun `GIVEN no server answer and more videos used than the limit WHEN asking THEN counts none left`() = runTest {
        // Given
        prepareScenario()
        listOf(genesisOne, genesisThree).forEach { chapter ->
            unlockRepository.addUnlock(
                chapter = chapter,
                source = ListeningUnlockSource.REWARDED,
            )
        }

        // When
        val access = useCase(genesisTwo)

        // Then
        assertEquals(
            ChapterListeningAccessModel.UnlockAvailable(
                rewardedRemainingToday = 0,
                isFreeUnlockAvailable = true,
                allowance = ListeningAllowanceModel(
                    hasRewardedUnlocks = true,
                    hasFreeUnlocks = true,
                ),
            ),
            access,
        )
    }

    private fun createStatus(
        isUnlimited: Boolean = false,
        rewardedRemainingToday: Int = 0,
        freeRemainingToday: Int = 0,
        hasRewardedUnlocks: Boolean = true,
        unlockedChapters: Set<ChapterLocationModel> = emptySet(),
    ): ListeningDayStatusModel = ListeningDayStatusModel(
        isUnlimited = isUnlimited,
        rewardedRemainingToday = rewardedRemainingToday,
        freeRemainingToday = freeRemainingToday,
        allowance = ListeningAllowanceModel(
            hasRewardedUnlocks = hasRewardedUnlocks,
            hasFreeUnlocks = true,
        ),
        unlockedChapters = unlockedChapters,
    )

    @Test
    fun `GIVEN a free chapter the server was not told about WHEN asking for another THEN it counts as spent`() =
        runTest {
            // Given
            prepareScenario(
                accountStatus = createStatus(
                    rewardedRemainingToday = 1,
                    freeRemainingToday = 1,
                ),
            )
            unlockRepository.addUnlock(
                chapter = genesisOne,
                source = ListeningUnlockSource.FREE,
            )

            // When
            val access = useCase(genesisTwo)

            // Then
            val unlock = assertIs<ChapterListeningAccessModel.UnlockAvailable>(access)
            assertEquals(1, unlock.rewardedRemainingToday)
            assertFalse(unlock.isFreeUnlockAvailable)
        }

    @Test
    fun `GIVEN a free chapter the server already counts WHEN asking for another THEN it is not counted twice`() =
        runTest {
            // Given
            prepareScenario(
                accountStatus = createStatus(
                    rewardedRemainingToday = 0,
                    freeRemainingToday = 1,
                    unlockedChapters = setOf(genesisOne),
                ),
            )
            unlockRepository.addUnlock(
                chapter = genesisOne,
                source = ListeningUnlockSource.FREE,
            )

            // When
            val access = useCase(genesisTwo)

            // Then
            assertTrue(assertIs<ChapterListeningAccessModel.UnlockAvailable>(access).isFreeUnlockAvailable)
        }

    private fun prepareScenario(
        isOpenOnDevice: Boolean = false,
        dailyLimit: Int? = null,
        freeDailyLimit: Int? = null,
        isSignedIn: Boolean = true,
        isDeviceCheckFailing: Boolean = false,
        accountStatus: ListeningDayStatusModel? = null,
    ) {
        unlockRepository = FakeChapterListeningUnlockRepository(accountStatus)
        val remoteConfig = FakeGetIntRemoteConfig(
            mapOf(
                "listening_rewarded_daily_limit" to dailyLimit,
                "listening_free_daily_limit" to freeDailyLimit,
            ),
        )
        useCase = GetChapterListeningAccessUseCase(
            getAuthenticatedUserId = { "user-1".takeIf { isSignedIn } },
            isChapterOpenOnDevice = {
                if (isDeviceCheckFailing) error("Billing unavailable")
                isOpenOnDevice
            },
            unlockRepository = unlockRepository,
            getIntRemoteConfig = remoteConfig,
        )
    }
}

private class FakeGetIntRemoteConfig(
    private val values: Map<String, Int?>,
) : GetIntRemoteConfig {
    override suspend fun invoke(
        key: String,
        default: Int,
    ): Int = values[key] ?: default
}
