package com.quare.bibleplanner.core.plan.domain.usecase

import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.plan.fake.book
import com.quare.bibleplanner.core.plan.fake.bookChapter
import com.quare.bibleplanner.core.plan.fake.chapterPlan
import com.quare.bibleplanner.core.plan.fake.day
import com.quare.bibleplanner.core.plan.fake.passage
import com.quare.bibleplanner.core.plan.fake.week
import com.quare.bibleplanner.core.plan.testing.FakePlanRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveUnreadPlanBooksUseCaseTest {
    private val today = LocalDate.parse("2026-01-10")
    private val startDateWithTodayAsFirstDay = today
    private val startDateWithTodayAsSecondDay = LocalDate.parse("2026-01-09")
    private val startDateWithTodayAsThirdDay = LocalDate.parse("2026-01-08")

    private val genesis1 = BookId.GEN to 1
    private val genesis2 = BookId.GEN to 2
    private val genesis3 = BookId.GEN to 3
    private val job1 = BookId.JOB to 1
    private val exodus1 = BookId.EXO to 1
    private val allChapters = setOf(genesis1, genesis2, genesis3, job1, exodus1)

    private val chronologicalWeek = week(
        number = 1,
        days = listOf(
            day(
                number = 1,
                passages = listOf(passageOf(genesis1)),
            ),
            day(
                number = 2,
                passages = listOf(
                    passageOf(genesis2),
                    passageOf(job1),
                    passageOf(genesis3),
                ),
            ),
            day(
                number = 3,
                passages = listOf(passageOf(exodus1)),
            ),
        ),
    )
    private val booksOrderWeek = week(
        number = 1,
        days = listOf(
            day(
                number = 1,
                passages = listOf(passageOf(genesis1)),
            ),
            day(
                number = 2,
                passages = listOf(passageOf(exodus1)),
            ),
        ),
    )

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var planRepository: FakePlanRepository
    private lateinit var booksRepository: FakeBooksRepository
    private lateinit var useCase: ObserveUnreadPlanBooksUseCase

    @Test
    fun `GIVEN a reader behind the plan WHEN observing THEN gives the books of the day they stopped at`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                readChapters = setOf(genesis1),
                startDate = startDateWithTodayAsThirdDay,
            )

            // When
            val books = useCase().first()

            // Then
            assertEquals(listOf(BookId.GEN, BookId.JOB), books)
        }

    @Test
    fun `GIVEN the reading of today unread WHEN observing THEN gives each of its books once in the order of the day`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(readChapters = setOf(genesis1))

            // When
            val books = useCase().first()

            // Then
            assertEquals(listOf(BookId.GEN, BookId.JOB), books)
        }

    @Test
    fun `GIVEN the reading of today done WHEN observing THEN gives the books of the day ahead`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                readChapters = setOf(genesis1),
                startDate = startDateWithTodayAsFirstDay,
            )

            // When
            val books = useCase().first()

            // Then
            assertEquals(listOf(BookId.GEN, BookId.JOB), books)
        }

    @Test
    fun `GIVEN a plan without a start date WHEN observing THEN gives the books of the first unread day`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                readChapters = setOf(genesis1),
                startDate = null,
            )

            // When
            val books = useCase().first()

            // Then
            assertEquals(listOf(BookId.GEN, BookId.JOB), books)
        }

    @Test
    fun `GIVEN only a later day read WHEN observing THEN gives the book of the earlier day left behind`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(readChapters = setOf(exodus1))

            // When
            val books = useCase().first()

            // Then
            assertEquals(listOf(BookId.GEN), books)
        }

    @Test
    fun `GIVEN the first book of the day already read WHEN observing THEN gives only the second`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(readChapters = setOf(genesis1, genesis2, genesis3))

            // When
            val books = useCase().first()

            // Then
            assertEquals(listOf(BookId.JOB), books)
        }

    @Test
    fun `GIVEN one of two passages of a book read WHEN observing THEN orders the books by their unread passages`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(readChapters = setOf(genesis1, genesis2))

            // When
            val books = useCase().first()

            // Then
            assertEquals(listOf(BookId.JOB, BookId.GEN), books)
        }

    @Test
    fun `GIVEN nothing read WHEN observing THEN gives no book`() = runTest(testDispatcher) {
        // Given
        prepareScenario(readChapters = emptySet())

        // When
        val books = useCase().first()

        // Then
        assertEquals(emptyList(), books)
    }

    @Test
    fun `GIVEN chapters read but no whole day WHEN observing THEN gives no book`() = runTest(testDispatcher) {
        // Given
        prepareScenario(readChapters = setOf(genesis2, job1))

        // When
        val books = useCase().first()

        // Then
        assertEquals(emptyList(), books)
    }

    @Test
    fun `GIVEN the whole plan read WHEN observing THEN gives no book`() = runTest(testDispatcher) {
        // Given
        prepareScenario(readChapters = allChapters)

        // When
        val books = useCase().first()

        // Then
        assertEquals(emptyList(), books)
    }

    @Test
    fun `GIVEN the chronological plan followed WHEN switching to the books order THEN gives the books of that plan`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(readChapters = setOf(genesis1))
            val emissions = collectBooks()

            // When
            planRepository.selectedReadingPlan.value = ReadingPlanType.BOOKS
            runCurrent()

            // Then
            assertEquals(
                listOf(
                    listOf(BookId.GEN, BookId.JOB),
                    listOf(BookId.EXO),
                ),
                emissions,
            )
        }

    @Test
    fun `GIVEN a day in progress WHEN its last chapters are read THEN gives the book of the next day`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(readChapters = setOf(genesis1))
            val emissions = collectBooks()

            // When
            booksRepository.books.value = booksWith(setOf(genesis1, genesis2, genesis3, job1))
            runCurrent()

            // Then
            assertEquals(
                listOf(
                    listOf(BookId.GEN, BookId.JOB),
                    listOf(BookId.EXO),
                ),
                emissions,
            )
        }

    @Test
    fun `GIVEN a day in progress WHEN a chapter of a later day is read THEN does not give the same books again`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(readChapters = setOf(genesis1))
            val emissions = collectBooks()

            // When
            booksRepository.books.value = booksWith(setOf(genesis1, exodus1))
            runCurrent()

            // Then
            assertEquals(listOf(listOf(BookId.GEN, BookId.JOB)), emissions)
        }

    private fun TestScope.collectBooks(): List<List<BookId>> {
        val emissions = mutableListOf<List<BookId>>()
        backgroundScope.launch { useCase().collect(emissions::add) }
        runCurrent()
        return emissions
    }

    private fun passageOf(chapter: Pair<BookId, Int>): PassageModel {
        val (bookId, number) = chapter
        return passage(
            bookId = bookId,
            chapters = listOf(
                chapterPlan(
                    bookId = bookId,
                    number = number,
                ),
            ),
        )
    }

    private fun booksWith(readChapters: Set<Pair<BookId, Int>>): List<BookDataModel> = allChapters
        .groupBy(Pair<BookId, Int>::first)
        .map { (bookId, chapters) ->
            book(
                bookId = bookId,
                chapters = chapters.map { chapter ->
                    bookChapter(
                        number = chapter.second,
                        verseCount = 3,
                        isRead = chapter in readChapters,
                    )
                },
                isRead = readChapters.containsAll(chapters),
            )
        }

    private fun prepareScenario(
        readChapters: Set<Pair<BookId, Int>>,
        startDate: LocalDate? = startDateWithTodayAsSecondDay,
    ) {
        planRepository = FakePlanRepository(
            plans = mapOf(
                ReadingPlanType.CHRONOLOGICAL to listOf(chronologicalWeek),
                ReadingPlanType.BOOKS to listOf(booksOrderWeek),
            ),
            startDate = startDate,
            selectedReadingPlan = ReadingPlanType.CHRONOLOGICAL,
        )
        booksRepository = FakeBooksRepository(booksWith(readChapters))
        useCase = ObserveUnreadPlanBooksUseCase(
            planRepository = planRepository,
            getPlansByWeek = GetPlansByWeekUseCase(
                planRepository = planRepository,
                booksRepository = booksRepository,
                getPlannedReadDateForDayUseCase = GetPlannedReadDateForDayUseCase(),
                observeToday = { flowOf(today) },
                scoringDispatcher = testDispatcher,
            ),
            resolvePlanStatus = ResolvePlanStatusUseCase(),
            getToday = { today },
        )
    }
}
