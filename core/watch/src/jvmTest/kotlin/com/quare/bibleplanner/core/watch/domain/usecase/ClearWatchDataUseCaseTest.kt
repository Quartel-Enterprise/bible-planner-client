package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.books.domain.usecase.ClearLocalReadingDataUseCase
import com.quare.bibleplanner.core.books.testing.FakeBibleRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.plan.domain.usecase.EnsureDefaultPlanStartDateUseCase
import com.quare.bibleplanner.core.plan.testing.FakePlanRepository
import com.quare.bibleplanner.core.plan.testing.InMemoryBibleDatabase
import com.quare.bibleplanner.core.provider.room.dao.BookDao
import com.quare.bibleplanner.core.watch.fake.FakeWatchProStatusRepository
import com.quare.bibleplanner.core.watch.fake.FakeWatchSyncRepository
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull

internal class ClearWatchDataUseCaseTest {
    private val testDispatcher = StandardTestDispatcher()
    private val now = 2_000L

    private lateinit var database: InMemoryBibleDatabase
    private lateinit var bookDao: BookDao
    private lateinit var planRepository: FakePlanRepository
    private lateinit var watchSyncRepository: FakeWatchSyncRepository
    private lateinit var watchProStatusRepository: FakeWatchProStatusRepository
    private lateinit var bibleRepository: FakeBibleRepository
    private lateinit var useCase: ClearWatchDataUseCase
    private var syncedWipes = 0

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun `GIVEN a watch with the data of an account WHEN clearing it THEN no reading or sync of it is left`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(onSyncedWipe = {})

            // When
            useCase()

            // Then
            assertFalse(checkNotNull(bookDao.getBookById(BookId.GEN.name)).isRead)
            assertEquals(1, syncedWipes)
            assertNull(watchSyncRepository.lastSyncTimestamp.value)
            assertFalse(watchProStatusRepository.isProState.value)
            assertEquals(DEFAULT_VERSION_ID, bibleRepository.selectedVersionId.value)
        }

    @Test
    fun `GIVEN a synced wipe that drops the plan start date WHEN clearing THEN the plan starts today`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(onSyncedWipe = { planRepository.seededTimestamps.clear() })

            // When
            useCase()

            // Then
            assertEquals(listOf(now), planRepository.seededTimestamps)
        }

    @Test
    fun `GIVEN synced data that cannot be erased WHEN clearing THEN fails instead of passing for erased`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(onSyncedWipe = { error("disk full") })

            // When
            val result = runCatching { useCase() }

            // Then
            assertIs<IllegalStateException>(result.exceptionOrNull())
        }

    private suspend fun prepareScenario(onSyncedWipe: () -> Unit) {
        syncedWipes = 0
        database = InMemoryBibleDatabase(testDispatcher)
        database.insertBook(
            bookId = BookId.GEN,
            versesPerChapter = listOf(1),
        )
        bookDao = database.database.bookDao()
        bookDao.updateBookReadStatus(
            bookId = BookId.GEN.name,
            isRead = true,
        )
        planRepository = FakePlanRepository(
            plans = emptyMap(),
            startDate = null,
            selectedReadingPlan = ReadingPlanType.CHRONOLOGICAL,
        )
        watchSyncRepository = FakeWatchSyncRepository(lastSyncTimestamp = 1_000L)
        watchProStatusRepository = FakeWatchProStatusRepository(isPro = true)
        bibleRepository = FakeBibleRepository(
            bibles = emptyList(),
            selectedVersionId = DEFAULT_VERSION_ID,
        ).apply { applySyncedVersionId("ACF") }
        useCase = ClearWatchDataUseCase(
            bibleRepository = bibleRepository,
            clearLocalReadingData = ClearLocalReadingDataUseCase(bookDao),
            clearAllSyncedLocalData = {
                syncedWipes++
                onSyncedWipe()
            },
            ensureDefaultPlanStartDate = EnsureDefaultPlanStartDateUseCase(
                planRepository = planRepository,
                currentTimestampProvider = { now },
            ),
            watchSyncRepository = watchSyncRepository,
            watchProStatusRepository = watchProStatusRepository,
        )
    }

    private companion object {
        const val DEFAULT_VERSION_ID = "NIV"
    }
}
