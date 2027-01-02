package com.quare.bibleplanner.core.todayreading.domain.usecase.impl

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.quare.bibleplanner.core.books.di.booksModule
import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.date.LocalDateTimeProvider
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.plan.di.planModule
import com.quare.bibleplanner.core.plan.domain.repository.PlanRepository
import com.quare.bibleplanner.core.plan.testing.InMemoryBibleDatabase
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import com.quare.bibleplanner.core.provider.room.db.AppDatabase
import com.quare.bibleplanner.core.provider.room.di.roomModule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import org.koin.core.Koin
import org.koin.core.module.Module
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * The books, the plan's preferences and their migration are the app's own, over an in-memory database: only the clock
 * and the preferences an older version wrote are fakes.
 */
internal class PrepareReadingDataUseCaseTest {
    private val testDispatcher = StandardTestDispatcher()
    private val installDate = LocalDate.parse("2026-01-10")
    private val chosenDate = LocalDate.parse("2026-01-05")
    private val laterDate = LocalDate.parse("2026-02-20")
    private var today = installDate

    private lateinit var database: InMemoryBibleDatabase
    private lateinit var koin: Koin
    private lateinit var booksRepository: BooksRepository
    private lateinit var planRepository: PlanRepository
    private lateinit var useCase: PrepareReadingDataUseCase

    @AfterTest
    fun tearDown() {
        koin.close()
        database.close()
    }

    @Test
    fun `GIVEN a fresh install WHEN preparing the data THEN writes the books and starts the plan today`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            useCase()

            // Then
            assertEquals(BookId.entries.toSet(), booksRepository.getBooks().map { book -> book.id }.toSet())
            assertTrue(booksRepository.isDatabaseInitialized())
            assertEquals(installDate, getStartDate())
        }

    @Test
    fun `GIVEN the data prepared on an earlier day WHEN preparing it again THEN keeps the start date`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            useCase()
            today = laterDate

            // When
            useCase()

            // Then
            assertEquals(installDate, getStartDate())
        }

    @Test
    fun `GIVEN a chapter read WHEN preparing the data again THEN leaves the books as they were`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            useCase()
            markFirstChapterOfGenesisAsRead()
            val booksBefore = booksRepository.getBooks()

            // When
            useCase()

            // Then
            val booksAfter = booksRepository.getBooks()
            assertEquals(booksBefore, booksAfter)
            assertEquals(1, booksAfter.sumOf { book -> book.chapters.count { chapter -> chapter.isRead } })
        }

    @Test
    fun `GIVEN a plan and a start date chosen WHEN preparing the data again THEN keeps both`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            useCase()
            planRepository.setSelectedReadingPlan(ReadingPlanType.BOOKS)
            planRepository.setStartPlanTimestamp(chosenDate.toTimestamp())

            // When
            useCase()

            // Then
            assertEquals(ReadingPlanType.BOOKS, getSelectedPlan())
            assertEquals(chosenDate, getStartDate())
        }

    @Test
    fun `GIVEN plan preferences an older version left WHEN preparing the data THEN keeps them over the default`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                mutablePreferencesOf(
                    longPreferencesKey("plan_start_date") to chosenDate.toTimestamp(),
                    stringPreferencesKey("selected_reading_plan") to "books",
                ),
            )

            // When
            useCase()

            // Then
            assertEquals(ReadingPlanType.BOOKS, getSelectedPlan())
            assertEquals(chosenDate, getStartDate())
        }

    // Pending is what the sync sends: the default must wait for the start date the account may already have.
    @Test
    fun `GIVEN plan preferences an older version left WHEN preparing the data THEN they wait to be synced`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                mutablePreferencesOf(longPreferencesKey("plan_start_date") to chosenDate.toTimestamp()),
            )

            // When
            useCase()

            // Then
            assertEquals(listOf("plan_start_date"), getPendingPreferenceKeys())
        }

    @Test
    fun `GIVEN a fresh install WHEN preparing the data THEN the default start date does not wait to be synced`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            useCase()

            // Then
            assertTrue(getPendingPreferenceKeys().isEmpty())
        }

    private suspend fun markFirstChapterOfGenesisAsRead() {
        val chapterDao = database.database.chapterDao()
        val chapter = chapterDao.getChaptersByBookId(BookId.GEN.name).first { chapter -> chapter.number == 1 }
        chapterDao.updateChapterReadStatus(
            chapterId = chapter.id,
            isRead = true,
            updatedAt = installDate.toTimestamp(),
        )
    }

    private suspend fun getStartDate(): LocalDate? = planRepository.getStartPlanTimestamp().first()

    private suspend fun getSelectedPlan(): ReadingPlanType = planRepository.getSelectedReadingPlanFlow().first()

    private suspend fun getPendingPreferenceKeys(): List<String> = database.database
        .syncedPreferenceDao()
        .getPending()
        .map { preference -> preference.key }

    private fun LocalDate.toTimestamp(): Long = atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

    private fun createFakesModule(legacyPreferences: Preferences): Module = module {
        single<AppDatabase> { database.database }
        single<DataStore<Preferences>> { FakePreferencesDataStore(legacyPreferences) }
        single<CurrentTimestampProvider> { CurrentTimestampProvider { today.toTimestamp() } }
        single<LocalDateTimeProvider> {
            LocalDateTimeProvider { timestamp ->
                Instant.fromEpochMilliseconds(timestamp).toLocalDateTime(TimeZone.UTC)
            }
        }
    }

    private fun prepareScenario(legacyPreferences: Preferences = mutablePreferencesOf()) {
        database = InMemoryBibleDatabase(testDispatcher)
        koin = koinApplication {
            modules(listOf(roomModule, booksModule, planModule, createFakesModule(legacyPreferences)))
        }.koin
        booksRepository = koin.get()
        planRepository = koin.get()
        useCase = PrepareReadingDataUseCase(
            migratePlanPreferencesToSyncStore = koin.get(),
            initializeBooksIfNeeded = koin.get(),
            ensureDefaultPlanStartDate = koin.get(),
        )
    }
}
