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
            isPro = true,
            isSignedIn = false,
        )

        // When
        val access = useCase(genesisOne)

        // Then
        assertEquals(ChapterListeningAccessModel.LoginRequired, access)
    }

    @Test
    fun `GIVEN a Pro user WHEN asking for a chapter THEN it is open`() = runTest {
        // Given
        prepareScenario(isPro = true)

        // When
        val access = useCase(genesisOne)

        // Then
        assertEquals(ChapterListeningAccessModel.Open, access)
    }

    @Test
    fun `GIVEN a free user with the daily unlock left WHEN asking THEN offers the unlock`() = runTest {
        // Given
        prepareScenario(isPro = false)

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
    fun `GIVEN a chapter unlocked today WHEN asking for it again THEN it is open`() = runTest {
        // Given
        prepareScenario(isPro = false)
        unlockRepository.addUnlock(
            chapter = genesisOne,
            source = ListeningUnlockSource.FREE,
        )

        // When
        val access = useCase(genesisOne)

        // Then
        assertEquals(ChapterListeningAccessModel.Open, access)
    }

    @Test
    fun `GIVEN the free chapter and the video of the day used WHEN asking for another THEN the limit is reached`() =
        runTest {
            // Given
            prepareScenario(isPro = false)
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
                isPro = false,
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
                isPro = false,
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
            isPro = false,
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
            isPro = false,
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
            isPro = false,
            isProCheckFailing = true,
        )

        // When
        val access = useCase(genesisOne)

        // Then
        assertEquals(ChapterListeningAccessModel.Open, access)
    }

    @Test
    fun `GIVEN a Pro user WHEN asking for a chapter THEN does not ask the server for the day`() = runTest {
        // Given
        prepareScenario(
            isPro = true,
            accountStatus = createStatus(),
        )

        // When
        val access = useCase(genesisOne)

        // Then
        assertEquals(ChapterListeningAccessModel.Open, access)
        assertEquals(0, unlockRepository.statusRequestCount)
    }

    @Test
    fun `GIVEN a chapter unlocked on this device WHEN the account has nothing left THEN opens it without asking`() =
        runTest {
            // Given
            prepareScenario(
                isPro = false,
                accountStatus = createStatus(),
            )
            unlockRepository.addUnlock(
                chapter = genesisOne,
                source = ListeningUnlockSource.FREE,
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
            isPro = false,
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
            isPro = false,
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
                isPro = false,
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
            isPro = false,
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
                isPro = false,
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
            prepareScenario(isPro = false)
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
        prepareScenario(isPro = false)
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

    private fun prepareScenario(
        isPro: Boolean,
        dailyLimit: Int? = null,
        freeDailyLimit: Int? = null,
        isSignedIn: Boolean = true,
        isProCheckFailing: Boolean = false,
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
            isChapterOpenOnDevice = IsChapterOpenOnDeviceUseCase(
                isProUser = {
                    if (isProCheckFailing) error("Billing unavailable")
                    isPro
                },
                unlockRepository = unlockRepository,
            ),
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
