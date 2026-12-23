package com.quare.bibleplanner.core.readingreminder.domain.usecase.impl

import com.quare.bibleplanner.core.books.domain.usecase.ResolveResumeReadTarget
import com.quare.bibleplanner.core.books.domain.usecase.ResolveResumeReadTargetUseCase
import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.plan.ScheduledDayModel
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.readingreminder.fake.book
import com.quare.bibleplanner.core.readingreminder.fake.passage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class OpenReminderDayUseCaseTest {
    private val location = PlanDayLocationModel(
        weekNumber = 3,
        dayNumber = 5,
        readingPlanType = ReadingPlanType.BOOKS,
    )
    private val dayPassages = listOf(
        passage(
            bookId = BookId.GEN,
            chapterNumbers = listOf(1, 2),
        ),
        passage(
            bookId = BookId.EXO,
            chapterNumbers = listOf(1, 2),
        ),
    )
    private val commands = mutableListOf<NavigationCommand>()
    private val trackedEvents = mutableListOf<Pair<String, Map<String, Any>>>()
    private lateinit var useCase: OpenReminderDayUseCase

    @Test
    fun `GIVEN an unread day WHEN opening it THEN shows the reader on its first chapter`() = runTest {
        // Given
        prepareScenario()

        // When
        useCase(location)

        // Then
        assertEquals(
            listOf<NavigationCommand>(
                readerCommand(
                    bookId = BookId.GEN,
                    chapterNumber = 1,
                ),
            ),
            commands,
        )
    }

    @Test
    fun `GIVEN part of the day read since the notification WHEN opening it THEN shows the first unread chapter`() =
        runTest {
            // Given
            prepareScenario(
                readGenesisChapters = setOf(1, 2),
                readExodusChapters = setOf(1),
            )

            // When
            useCase(location)

            // Then
            assertEquals(
                listOf<NavigationCommand>(
                    readerCommand(
                        bookId = BookId.EXO,
                        chapterNumber = 2,
                    ),
                ),
                commands,
            )
        }

    @Test
    fun `GIVEN a day of the plan WHEN opening it THEN tracks the opened notification`() = runTest {
        // Given
        prepareScenario()

        // When
        useCase(location)

        // Then
        assertEquals(
            listOf("notification_opened" to mapOf<String, Any>("type" to "reading_reminder")),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN a day that no longer exists WHEN opening it THEN opens nothing`() = runTest {
        // Given
        prepareScenario(passages = null)

        // When
        useCase(location)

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

    private fun readerCommand(
        bookId: BookId,
        chapterNumber: Int,
    ): NavigationCommand = NavigationCommand.NavigateOrPopTo(
        ReadNavRoute(
            bookId = bookId.name,
            chapterNumber = chapterNumber,
            isChapterRead = false,
            isFromBookDetails = false,
            targetVerseNumbers = emptyList(),
        ),
    )

    private fun TestScope.prepareScenario(
        passages: List<PassageModel>? = dayPassages,
        readGenesisChapters: Set<Int> = emptySet(),
        readExodusChapters: Set<Int> = emptySet(),
        resolveResumeReadTarget: ResolveResumeReadTarget = ResolveResumeReadTargetUseCase(
            FakeBooksRepository(
                listOf(
                    book(
                        bookId = BookId.GEN,
                        chapterCount = 3,
                        readChapters = readGenesisChapters,
                    ),
                    book(
                        bookId = BookId.EXO,
                        chapterCount = 3,
                        readChapters = readExodusChapters,
                    ),
                ),
            ),
        ),
    ) {
        val navigator = Navigator()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            navigator.commands.collect(commands::add)
        }
        useCase = OpenReminderDayUseCase(
            getScheduledDay = { weekNumber, dayNumber, readingPlanType ->
                val requestedLocation = PlanDayLocationModel(
                    weekNumber = weekNumber,
                    dayNumber = dayNumber,
                    readingPlanType = readingPlanType,
                )
                passages
                    ?.takeIf { requestedLocation == location }
                    ?.let { dayPassages ->
                        ScheduledDayModel(
                            number = dayNumber,
                            passages = dayPassages,
                            plannedReadDate = null,
                        )
                    }
            },
            resolveResumeReadTarget = resolveResumeReadTarget,
            navigator = navigator,
            trackEvent = { name, params -> trackedEvents += name to params },
        )
    }
}
