package com.quare.bibleplanner.core.todayreading.domain.usecase.impl

import com.quare.bibleplanner.core.books.domain.usecase.ResolveResumeReadTarget
import com.quare.bibleplanner.core.books.domain.usecase.ResolveResumeReadTargetUseCase
import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.plan.ScheduledDayModel
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.todayreading.fake.book
import com.quare.bibleplanner.core.todayreading.fake.chaptersPassage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class OpenDayToReadUseCaseTest {
    private val location = PlanDayLocationModel(
        weekNumber = 3,
        dayNumber = 5,
        readingPlanType = ReadingPlanType.BOOKS,
    )
    private val dayPassages = listOf(BookId.GEN, BookId.EXO).map { bookId ->
        chaptersPassage(
            bookId = bookId,
            chapterNumbers = 1..2,
        )
    }
    private val booksRepository = FakeBooksRepository(
        createBooks(
            readGenesisChapters = emptySet(),
            readExodusChapters = emptySet(),
        ),
    )
    private val commands = mutableListOf<NavigationCommand>()
    private lateinit var useCase: OpenDayToReadUseCase

    @Test
    fun `GIVEN an unread day WHEN opening it THEN shows the reader on its first chapter`() = runTest {
        // Given
        prepareScenario()

        // When
        useCase(location)

        // Then
        assertOpened(
            bookId = BookId.GEN,
            chapterNumber = 1,
        )
    }

    @Test
    fun `GIVEN part of the day read since it was drawn WHEN opening it THEN shows the first unread chapter`() =
        runTest {
            // Given
            prepareScenario()
            booksRepository.books.value = createBooks(
                readGenesisChapters = setOf(1, 2),
                readExodusChapters = setOf(1),
            )

            // When
            useCase(location)

            // Then
            assertOpened(
                bookId = BookId.EXO,
                chapterNumber = 2,
            )
        }

    @Test
    fun `GIVEN a day that is not in the plan WHEN opening it THEN opens nothing`() = runTest {
        // Given
        prepareScenario()

        // When
        useCase(location.copy(weekNumber = 60))

        // Then
        assertTrue(commands.isEmpty())
    }

    @Test
    fun `GIVEN a day without passages WHEN opening it THEN opens nothing`() = runTest {
        // Given
        prepareScenario(passages = emptyList())

        // When
        useCase(location)

        // Then
        assertTrue(commands.isEmpty())
    }

    @Test
    fun `GIVEN the chapter can not be found WHEN opening the day THEN opens nothing`() = runTest {
        // Given
        prepareScenario(resolveResumeReadTarget = { Result.failure(IllegalStateException("no database")) })

        // When
        useCase(location)

        // Then
        assertTrue(commands.isEmpty())
    }

    private fun assertOpened(
        bookId: BookId,
        chapterNumber: Int,
    ) {
        val route = ReadNavRoute(
            bookId = bookId.name,
            chapterNumber = chapterNumber,
            isChapterRead = false,
            isFromBookDetails = false,
            targetVerseNumbers = emptyList(),
        )
        assertEquals(listOf<NavigationCommand>(NavigationCommand.NavigateOrPopTo(route)), commands)
    }

    private fun createBooks(
        readGenesisChapters: Set<Int>,
        readExodusChapters: Set<Int>,
    ): List<BookDataModel> = listOf(
        BookId.GEN to readGenesisChapters,
        BookId.EXO to readExodusChapters,
    ).map { (bookId, readChapters) ->
        book(
            bookId = bookId,
            chapterCount = 3,
            readChapters = readChapters,
        )
    }

    private fun TestScope.prepareScenario(
        passages: List<PassageModel> = dayPassages,
        resolveResumeReadTarget: ResolveResumeReadTarget = ResolveResumeReadTargetUseCase(booksRepository),
    ) {
        val navigator = Navigator()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            navigator.commands.collect(commands::add)
        }
        useCase = OpenDayToReadUseCase(
            getScheduledDay = { weekNumber, dayNumber, readingPlanType ->
                val requestedLocation = PlanDayLocationModel(
                    weekNumber = weekNumber,
                    dayNumber = dayNumber,
                    readingPlanType = readingPlanType,
                )
                ScheduledDayModel(
                    number = dayNumber,
                    passages = passages,
                    plannedReadDate = null,
                ).takeIf { requestedLocation == location }
            },
            resolveResumeReadTarget = resolveResumeReadTarget,
            navigator = navigator,
        )
    }
}
