package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import androidx.datastore.preferences.core.emptyPreferences
import com.quare.bibleplanner.core.chapterlistening.data.repository.ChapterListeningUnlockRepositoryImpl
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningAvailabilityModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningBlockReason
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningPermissionModel
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ListeningDateProvider
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import com.quare.bibleplanner.core.remoteconfig.domain.usecase.base.GetIntRemoteConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

// Runs over the real access rule and unlock record, so what a request spends is what the next one finds.
internal class RequestChapterListeningUseCaseTest {
    private val today = LocalDate(
        year = 2026,
        month = 10,
        day = 4,
    )
    private val genesisOne = ChapterLocationModel(
        bookId = BookId.GEN,
        chapterNumber = 1,
    )
    private val genesisTwo = ChapterLocationModel(
        bookId = BookId.GEN,
        chapterNumber = 2,
    )
    private lateinit var useCase: RequestChapterListeningUseCase
    private lateinit var unlockRepository: ChapterListeningUnlockRepositoryImpl
    private lateinit var trackedEvents: MutableList<String>

    @Test
    fun `GIVEN a free user with the free chapter of the day WHEN requesting THEN allows it and spends the chapter`() =
        runTest {
            // Given
            prepareScenario()

            // When
            val permission = useCase(genesisOne)

            // Then
            assertEquals(ChapterListeningPermissionModel.Allowed, permission)
            assertEquals(setOf(genesisOne), unlockRepository.getUnlockedChapters(today))
            assertEquals(listOf("chapter_listening_free_unlocked"), trackedEvents)
        }

    @Test
    fun `GIVEN a chapter already unlocked today WHEN requesting it THEN allows it without spending anything`() =
        runTest {
            // Given
            prepareScenario(unlockedToday = setOf(genesisOne))

            // When
            val permission = useCase(genesisOne)

            // Then
            assertEquals(ChapterListeningPermissionModel.Allowed, permission)
            assertNothingSpent(unlockedBefore = setOf(genesisOne))
        }

    @Test
    fun `GIVEN a Pro user WHEN requesting THEN allows it without spending anything`() = runTest {
        // Given
        prepareScenario(isPro = true)

        // When
        val permission = useCase(genesisOne)

        // Then
        assertEquals(ChapterListeningPermissionModel.Allowed, permission)
        assertNothingSpent()
    }

    @Test
    fun `GIVEN a signed-out person WHEN requesting THEN blocks it until they sign in`() = runTest {
        // Given
        prepareScenario(isSignedIn = false)

        // When
        val permission = useCase(genesisOne)

        // Then
        assertEquals(blocked(ChapterListeningBlockReason.NOT_SIGNED_IN), permission)
        assertNothingSpent()
    }

    @Test
    fun `GIVEN the free chapter of the day used WHEN requesting another THEN blocks it for the daily limit`() =
        runTest {
            // Given
            prepareScenario(unlockedToday = setOf(genesisOne))

            // When
            val permission = useCase(genesisTwo)

            // Then
            assertEquals(blocked(ChapterListeningBlockReason.DAILY_LIMIT_REACHED), permission)
            assertNothingSpent(unlockedBefore = setOf(genesisOne))
        }

    @Test
    fun `GIVEN only a rewarded video could unlock it WHEN requesting THEN blocks it for the daily limit`() = runTest {
        // Given
        prepareScenario(
            unlockedToday = setOf(genesisOne),
            rewardedDailyLimit = 3,
        )

        // When
        val permission = useCase(genesisTwo)

        // Then
        assertEquals(blocked(ChapterListeningBlockReason.DAILY_LIMIT_REACHED), permission)
        assertNothingSpent(unlockedBefore = setOf(genesisOne))
    }

    @Test
    fun `GIVEN free chapters switched off WHEN requesting THEN leaves listening to Pro`() = runTest {
        // Given
        prepareScenario(
            rewardedDailyLimit = 0,
            freeDailyLimit = 0,
        )

        // When
        val permission = useCase(genesisOne)

        // Then
        assertEquals(blocked(ChapterListeningBlockReason.PRO_ONLY), permission)
        assertNothingSpent()
    }

    @Test
    fun `GIVEN a version without narration WHEN a free user requests THEN blocks it and keeps the free chapter`() =
        runTest {
            // Given
            prepareScenario(availability = flowOf(ChapterListeningAvailabilityModel.VERSION_NOT_ENABLED))

            // When
            val permission = useCase(genesisOne)

            // Then
            assertEquals(blocked(ChapterListeningBlockReason.VERSION_NOT_ENABLED), permission)
            assertNothingSpent()
        }

    @Test
    fun `GIVEN narration switched off for everyone WHEN a free user requests THEN blocks it and keeps the chapter`() =
        runTest {
            // Given
            prepareScenario(availability = flowOf(ChapterListeningAvailabilityModel.PAUSED))

            // When
            val permission = useCase(genesisOne)

            // Then
            assertEquals(blocked(ChapterListeningBlockReason.NARRATION_PAUSED), permission)
            assertNothingSpent()
        }

    @Test
    fun `GIVEN a version without narration WHEN a signed-out person requests THEN blames the version first`() =
        runTest {
            // Given
            prepareScenario(
                availability = flowOf(ChapterListeningAvailabilityModel.VERSION_NOT_ENABLED),
                isSignedIn = false,
            )

            // When
            val permission = useCase(genesisOne)

            // Then
            assertEquals(blocked(ChapterListeningBlockReason.VERSION_NOT_ENABLED), permission)
        }

    @Test
    fun `GIVEN the availability check fails WHEN a free user requests THEN allows it with the free chapter`() =
        runTest {
            // Given
            prepareScenario(availability = flow { error("Remote Config unavailable") })

            // When
            val permission = useCase(genesisOne)

            // Then
            assertEquals(ChapterListeningPermissionModel.Allowed, permission)
            assertEquals(setOf(genesisOne), unlockRepository.getUnlockedChapters(today))
        }

    @Test
    fun `GIVEN the availability check fails WHEN a signed-out person requests THEN still asks to sign in`() = runTest {
        // Given
        prepareScenario(
            availability = flow { error("Remote Config unavailable") },
            isSignedIn = false,
        )

        // When
        val permission = useCase(genesisOne)

        // Then
        assertEquals(blocked(ChapterListeningBlockReason.NOT_SIGNED_IN), permission)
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
            assertNothingSpent()
        }

    private fun blocked(reason: ChapterListeningBlockReason): ChapterListeningPermissionModel =
        ChapterListeningPermissionModel.Blocked(reason)

    private suspend fun assertNothingSpent(unlockedBefore: Set<ChapterLocationModel> = emptySet()) {
        assertEquals(unlockedBefore, unlockRepository.getUnlockedChapters(today))
        assertEquals(emptyList(), trackedEvents)
    }

    private suspend fun prepareScenario(
        availability: Flow<ChapterListeningAvailabilityModel> = flowOf(ChapterListeningAvailabilityModel.AVAILABLE),
        isSignedIn: Boolean = true,
        isPro: Boolean = false,
        unlockedToday: Set<ChapterLocationModel> = emptySet(),
        rewardedDailyLimit: Int = 1,
        freeDailyLimit: Int = 1,
    ) {
        val dateProvider = ListeningDateProvider(
            currentTimestampProvider = { 0L },
            localDateTimeProvider = { LocalDateTime(today, LocalTime(9, 0)) },
        )
        val remoteLimits = mapOf(
            "listening_rewarded_daily_limit" to rewardedDailyLimit,
            "listening_free_daily_limit" to freeDailyLimit,
        )
        trackedEvents = mutableListOf()
        unlockRepository = ChapterListeningUnlockRepositoryImpl(FakePreferencesDataStore(emptyPreferences()))
        unlockedToday.forEach { chapter ->
            unlockRepository.addUnlockedChapter(
                date = today,
                chapter = chapter,
            )
        }
        useCase = RequestChapterListeningUseCase(
            observeChapterListeningAvailability = { availability },
            getChapterListeningAccess = GetChapterListeningAccessUseCase(
                getAuthenticatedUserId = { "user-1".takeIf { isSignedIn } },
                isProUser = { isPro },
                unlockRepository = unlockRepository,
                dateProvider = dateProvider,
                getIntRemoteConfig = RemoteLimits(remoteLimits),
            ),
            unlockFreeChapterListening = UnlockFreeChapterListeningUseCase(
                recordChapterListeningUnlock = RecordChapterListeningUnlockUseCase(
                    unlockRepository = unlockRepository,
                    dateProvider = dateProvider,
                ),
                trackEvent = { name, _ -> trackedEvents += name },
            ),
        )
    }
}

private class RemoteLimits(
    private val values: Map<String, Int>,
) : GetIntRemoteConfig {
    override suspend fun invoke(
        key: String,
        default: Int,
    ): Int = values.getValue(key)
}
