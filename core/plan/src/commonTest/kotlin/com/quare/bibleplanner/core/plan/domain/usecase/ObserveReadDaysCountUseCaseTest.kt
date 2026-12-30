package com.quare.bibleplanner.core.plan.domain.usecase

import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.plan.WeekPlanModel
import com.quare.bibleplanner.core.plan.fake.book
import com.quare.bibleplanner.core.plan.fake.bookChapter
import com.quare.bibleplanner.core.plan.fake.chapterPlan
import com.quare.bibleplanner.core.plan.fake.day
import com.quare.bibleplanner.core.plan.fake.passage
import com.quare.bibleplanner.core.plan.fake.week
import com.quare.bibleplanner.core.plan.testing.FakePlanRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ObserveReadDaysCountUseCaseTest {
    private lateinit var booksRepository: FakeBooksRepository
    private lateinit var planRepository: FakePlanRepository
    private lateinit var useCase: ObserveReadDaysCountUseCase

    @BeforeTest
    fun setUp() {
        booksRepository = FakeBooksRepository(listOf(genesis(readChapters = setOf(1, 3))))
        planRepository = FakePlanRepository(
            plans = mapOf(
                ReadingPlanType.CHRONOLOGICAL to listOf(
                    chapterWeek(
                        number = 1,
                        chapters = listOf(1, 2),
                    ),
                    chapterWeek(
                        number = 2,
                        chapters = listOf(3),
                    ),
                ),
                ReadingPlanType.BOOKS to listOf(
                    chapterWeek(
                        number = 1,
                        chapters = listOf(1, 2),
                    ),
                ),
            ),
            startDate = null,
            selectedReadingPlan = ReadingPlanType.CHRONOLOGICAL,
        )
        useCase = ObserveReadDaysCountUseCase(
            getPlansByWeekUseCase = GetPlansByWeekUseCase(
                planRepository = planRepository,
                booksRepository = booksRepository,
                getPlannedReadDateForDayUseCase = GetPlannedReadDateForDayUseCase(),
                observeToday = { flowOf(LocalDate.parse("2026-01-10")) },
            ),
            planRepository = planRepository,
        )
    }

    @Test
    fun `GIVEN days read with a gap WHEN observing THEN counts every read day of the selected plan`() = runTest {
        // When
        val readDays = useCase().first()

        // Then
        assertEquals(
            expected = 2,
            actual = readDays,
        )
    }

    @Test
    fun `GIVEN another plan was selected WHEN observing THEN counts the days of that plan`() = runTest {
        // Given
        planRepository.setSelectedReadingPlan(ReadingPlanType.BOOKS)

        // When
        val readDays = useCase().first()

        // Then
        assertEquals(
            expected = 1,
            actual = readDays,
        )
    }

    private fun genesis(readChapters: Set<Int>): BookDataModel = book(
        bookId = BookId.GEN,
        chapters = (1..3).map { number ->
            bookChapter(
                number = number,
                verseCount = 2,
                isRead = number in readChapters,
            )
        },
    )

    private fun chapterWeek(
        number: Int,
        chapters: List<Int>,
    ): WeekPlanModel = week(
        number = number,
        days = chapters.mapIndexed { index, chapter ->
            day(
                number = index + 1,
                passages = listOf(
                    passage(
                        bookId = BookId.GEN,
                        chapters = listOf(
                            chapterPlan(
                                bookId = BookId.GEN,
                                number = chapter,
                            ),
                        ),
                    ),
                ),
            )
        },
    )
}
