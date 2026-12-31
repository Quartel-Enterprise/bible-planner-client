package com.quare.bibleplanner.feature.read.presentation.daycompletion

import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.route.DayReadingCompleteNavRoute
import com.quare.bibleplanner.core.model.route.DayStudyNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.preferences.studysuggestion.domain.model.StudySuggestionMode
import com.quare.bibleplanner.core.preferences.studysuggestion.domain.model.StudySuggestionSettingsModel
import com.quare.bibleplanner.core.review.domain.DayCelebration
import com.quare.bibleplanner.core.review.domain.model.ReviewTrigger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
internal class ReadDayCompletionTest {
    private val completedDay = PlanDayLocationModel(
        weekNumber = 1,
        dayNumber = 2,
        readingPlanType = ReadingPlanType.CHRONOLOGICAL,
    )
    private val dayReadingCompleteCommand: NavigationCommand = NavigationCommand.Navigate(
        DayReadingCompleteNavRoute(
            dayNumber = 2,
            weekNumber = 1,
            readingPlanType = "CHRONOLOGICAL",
        ),
    )
    private val dialogSettings = StudySuggestionSettingsModel(
        isEnabled = true,
        mode = StudySuggestionMode.DIALOG,
    )
    private val bannerSettings = StudySuggestionSettingsModel(
        isEnabled = true,
        mode = StudySuggestionMode.BANNER,
    )
    private val disabledSettings = StudySuggestionSettingsModel(
        isEnabled = false,
        mode = StudySuggestionMode.BANNER,
    )
    private val readRoute = ReadNavRoute(
        bookId = "GEN",
        chapterNumber = 3,
        isChapterRead = false,
        isFromBookDetails = false,
        targetVerseNumbers = emptyList(),
    )
    private val dayStudyRoute = DayStudyNavRoute(
        dayNumber = 2,
        weekNumber = 1,
        readingPlanType = "CHRONOLOGICAL",
    )

    private val longerThanAnyWait = 1.minutes

    private lateinit var dayCompletion: ReadDayCompletion
    private lateinit var dayCelebration: DayCelebration
    private lateinit var commands: List<NavigationCommand>
    private lateinit var lookedUpChapters: List<ChapterLocationModel>
    private lateinit var navigator: Navigator
    private lateinit var appBackStack: AppBackStack
    private lateinit var readerScope: CoroutineScope
    private lateinit var readDaysCount: MutableStateFlow<Int>
    private lateinit var reviewTriggers: List<ReviewTrigger>

    @Test
    fun `GIVEN the suggestion settings not loaded yet WHEN presenting a day THEN opens the day-complete sheet`() =
        runTest {
            // Given
            prepareScenario(studySuggestionSettings = emptyFlow())

            // When
            dayCompletion.present(completedDay)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(dayReadingCompleteCommand),
                actual = commands,
            )
            assertNull(dayCompletion.banner.value)
        }

    @Test
    fun `GIVEN the suggestion disabled WHEN presenting a day THEN keeps quiet about the finished day`() = runTest {
        // Given
        prepareScenario(studySuggestionSettings = flowOf(disabledSettings))

        // When
        dayCompletion.present(completedDay)
        runCurrent()

        // Then
        assertTrue(commands.isEmpty())
        assertNull(dayCompletion.banner.value)
    }

    @Test
    fun `GIVEN the suggestion in banner mode WHEN presenting a day THEN shows the banner instead of the sheet`() =
        runTest {
            // Given
            prepareScenario(studySuggestionSettings = flowOf(bannerSettings))

            // When
            dayCompletion.present(completedDay)
            runCurrent()

            // Then
            assertEquals(
                expected = completedDay,
                actual = dayCompletion.banner.value,
            )
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN the suggestion in dialog mode WHEN presenting a day THEN opens the day-complete sheet`() = runTest {
        // Given
        prepareScenario(studySuggestionSettings = flowOf(dialogSettings))

        // When
        dayCompletion.present(completedDay)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(dayReadingCompleteCommand),
            actual = commands,
        )
        assertNull(dayCompletion.banner.value)
    }

    @Test
    fun `GIVEN a shown banner WHEN dismissing it THEN clears it`() = runTest {
        // Given
        prepareScenario(studySuggestionSettings = flowOf(bannerSettings))
        dayCompletion.present(completedDay)

        // When
        dayCompletion.dismissBanner()

        // Then
        assertNull(dayCompletion.banner.value)
    }

    @Test
    fun `GIVEN a chapter that completes a day WHEN checking it THEN looks the day up by chapter and presents it`() =
        runTest {
            // Given
            prepareScenario(
                studySuggestionSettings = flowOf(dialogSettings),
                completedDayForChapter = completedDay,
            )

            // When
            dayCompletion.checkChapter(
                bookId = BookId.GEN,
                chapterNumber = 3,
            )
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(
                    ChapterLocationModel(
                        bookId = BookId.GEN,
                        chapterNumber = 3,
                    ),
                ),
                actual = lookedUpChapters,
            )
            assertEquals(
                expected = listOf(dayReadingCompleteCommand),
                actual = commands,
            )
        }

    @Test
    fun `GIVEN a chapter that completes no day WHEN checking it THEN presents nothing`() = runTest {
        // Given
        prepareScenario(
            studySuggestionSettings = flowOf(bannerSettings),
            completedDayForChapter = null,
        )

        // When
        dayCompletion.checkChapter(
            bookId = BookId.GEN,
            chapterNumber = 3,
        )
        runCurrent()

        // Then
        assertTrue(commands.isEmpty())
        assertNull(dayCompletion.banner.value)
    }

    @Test
    fun `GIVEN the suggestion in dialog mode WHEN the sheet opens THEN asks for no review yet`() = runTest {
        // Given
        prepareScenario(studySuggestionSettings = flowOf(dialogSettings))

        // When
        dayCompletion.present(completedDay)
        runCurrent()

        // Then
        assertTrue(reviewTriggers.isEmpty())
    }

    @Test
    fun `GIVEN the day-complete sheet open WHEN a back gesture closes it THEN asks for a review`() = runTest {
        // Given
        prepareScenario(studySuggestionSettings = flowOf(dialogSettings))
        dayCompletion.present(completedDay)
        runCurrent()

        // When
        appBackStack.navigateBack()
        runCurrent()

        // Then
        assertEquals(listOf(ReviewTrigger.DAY_COMPLETED), reviewTriggers)
    }

    @Test
    fun `GIVEN a sheet opened before the settings loaded WHEN it closes THEN asks for a review`() = runTest {
        // Given
        prepareScenario(studySuggestionSettings = emptyFlow())
        dayCompletion.present(completedDay)
        runCurrent()

        // When
        appBackStack.navigateBack()
        runCurrent()

        // Then
        assertEquals(listOf(ReviewTrigger.DAY_COMPLETED), reviewTriggers)
    }

    @Test
    fun `GIVEN the sheet open WHEN its button opens the study of the day THEN asks for no review`() = runTest {
        // Given
        prepareScenario(studySuggestionSettings = flowOf(dialogSettings))
        dayCompletion.present(completedDay)
        runCurrent()

        // When
        navigator.navigateReplacingTop(dayStudyRoute)
        runCurrent()

        // Then
        assertTrue(reviewTriggers.isEmpty())
    }

    @Test
    fun `GIVEN one day presented twice with its sheet open WHEN the sheet closes THEN asks for a single review`() =
        runTest {
            // Given
            prepareScenario(studySuggestionSettings = flowOf(dialogSettings))
            dayCompletion.present(completedDay)
            runCurrent()
            dayCompletion.present(completedDay)
            runCurrent()

            // When
            appBackStack.navigateBack()
            runCurrent()

            // Then
            assertEquals(listOf(ReviewTrigger.DAY_COMPLETED), reviewTriggers)
        }

    @Test
    fun `GIVEN the suggestion in banner mode WHEN the banner shows THEN asks for no review yet`() = runTest {
        // Given
        prepareScenario(studySuggestionSettings = flowOf(bannerSettings))

        // When
        dayCompletion.present(completedDay)
        runCurrent()

        // Then
        assertTrue(reviewTriggers.isEmpty())
    }

    @Test
    fun `GIVEN a shown banner WHEN dismissing it THEN asks for a review`() = runTest {
        // Given
        prepareScenario(studySuggestionSettings = flowOf(bannerSettings))
        dayCompletion.present(completedDay)
        runCurrent()

        // When
        dayCompletion.dismissBanner()
        runCurrent()

        // Then
        assertEquals(listOf(ReviewTrigger.DAY_COMPLETED), reviewTriggers)
    }

    @Test
    fun `GIVEN the suggestion in banner mode WHEN presenting a day THEN celebrates it until it is dismissed`() =
        runTest {
            // Given
            prepareScenario(studySuggestionSettings = flowOf(bannerSettings))

            // When
            dayCompletion.present(completedDay)
            val isShownBeforeDismissing = dayCelebration.isShown
            dayCompletion.dismissBanner()

            // Then
            assertTrue(isShownBeforeDismissing)
            assertFalse(dayCelebration.isShown)
        }

    @Test
    fun `GIVEN a shown banner WHEN the reader goes away THEN no longer celebrates the day`() = runTest {
        // Given
        prepareScenario(studySuggestionSettings = flowOf(bannerSettings))
        dayCompletion.present(completedDay)

        // When
        readerScope.cancel()
        runCurrent()

        // Then
        assertFalse(dayCelebration.isShown)
    }

    @Test
    fun `GIVEN a shown banner WHEN dismissing it twice THEN asks for a single review`() = runTest {
        // Given
        prepareScenario(studySuggestionSettings = flowOf(bannerSettings))
        dayCompletion.present(completedDay)
        runCurrent()

        // When
        repeat(2) { dayCompletion.dismissBanner() }
        runCurrent()

        // Then
        assertEquals(listOf(ReviewTrigger.DAY_COMPLETED), reviewTriggers)
    }

    @Test
    fun `GIVEN a shown banner WHEN its button opens the study of the day THEN asks for no review`() = runTest {
        // Given
        prepareScenario(studySuggestionSettings = flowOf(bannerSettings))
        dayCompletion.present(completedDay)
        runCurrent()

        // When
        navigator.navigate(dayStudyRoute)
        dayCompletion.dismissBanner()
        runCurrent()

        // Then
        assertTrue(reviewTriggers.isEmpty())
    }

    @Test
    fun `GIVEN a shown banner WHEN its button opens the paywall THEN asks for no review`() = runTest {
        // Given
        prepareScenario(studySuggestionSettings = flowOf(bannerSettings))
        dayCompletion.present(completedDay)
        runCurrent()

        // When
        navigator.navigate(PaywallNavRoute(PaywallEntrySource.DAY_STUDY))
        dayCompletion.dismissBanner()
        runCurrent()

        // Then
        assertTrue(reviewTriggers.isEmpty())
    }

    @Test
    fun `GIVEN the suggestion disabled WHEN presenting a day THEN asks for a review right away`() = runTest {
        // Given
        prepareScenario(studySuggestionSettings = flowOf(disabledSettings))

        // When
        dayCompletion.present(completedDay)
        runCurrent()

        // Then
        assertEquals(listOf(ReviewTrigger.DAY_COMPLETED), reviewTriggers)
    }

    @Test
    fun `GIVEN the suggestion disabled WHEN presenting the same day twice THEN asks for a single review`() = runTest {
        // Given
        prepareScenario(studySuggestionSettings = flowOf(disabledSettings))

        // When
        repeat(2) { dayCompletion.present(completedDay) }
        runCurrent()

        // Then
        assertEquals(listOf(ReviewTrigger.DAY_COMPLETED), reviewTriggers)
    }

    @Test
    fun `GIVEN the sheet open WHEN the reader goes away before it closes THEN asks for no review`() = runTest {
        // Given
        prepareScenario(studySuggestionSettings = flowOf(dialogSettings))
        dayCompletion.present(completedDay)
        runCurrent()

        // When
        readerScope.cancel()
        appBackStack.navigateBack()
        runCurrent()

        // Then
        assertTrue(reviewTriggers.isEmpty())
    }

    @Test
    fun `GIVEN a dismissed banner WHEN the reader goes away before the day is saved THEN asks for no review`() =
        runTest {
            // Given
            prepareScenario(
                studySuggestionSettings = flowOf(bannerSettings),
                initialReadDays = 2,
            )
            dayCompletion.present(completedDay)
            dayCompletion.dismissBanner()
            runCurrent()

            // When
            readerScope.cancel()
            readDaysCount.value = 3
            runCurrent()

            // Then
            assertTrue(reviewTriggers.isEmpty())
        }

    @Test
    fun `GIVEN nothing was celebrated WHEN waiting for the day to close THEN answers no at once`() = runTest {
        // Given
        prepareScenario(studySuggestionSettings = flowOf(dialogSettings))

        // When
        val hasCelebratedDay = dayCompletion.awaitClosed()

        // Then
        assertFalse(hasCelebratedDay)
        assertEquals(0, currentTime)
    }

    @Test
    fun `GIVEN a day finished with the suggestion disabled WHEN waiting for it to close THEN answers no at once`() =
        runTest {
            // Given
            prepareScenario(studySuggestionSettings = flowOf(disabledSettings))
            dayCompletion.present(completedDay)

            // When
            val hasCelebratedDay = dayCompletion.awaitClosed()

            // Then
            assertFalse(hasCelebratedDay)
            assertEquals(0, currentTime)
        }

    @Test
    fun `GIVEN the sheet open WHEN it leaves the back stack THEN the wait for its close ends only then`() = runTest {
        // Given
        prepareScenario(studySuggestionSettings = flowOf(dialogSettings))
        dayCompletion.present(completedDay)
        val closing = backgroundScope.async { dayCompletion.awaitClosed() }
        advanceTimeBy(longerThanAnyWait)
        val isWaitingWhileOpen = closing.isActive

        // When
        appBackStack.navigateBack()
        runCurrent()

        // Then
        assertTrue(isWaitingWhileOpen)
        assertTrue(closing.isCompleted)
        assertTrue(closing.await())
    }

    @Test
    fun `GIVEN a shown banner WHEN dismissing it THEN the wait for its close ends only then`() = runTest {
        // Given
        prepareScenario(studySuggestionSettings = flowOf(bannerSettings))
        dayCompletion.present(completedDay)
        val closing = backgroundScope.async { dayCompletion.awaitClosed() }
        advanceTimeBy(longerThanAnyWait)
        val isWaitingWhileShown = closing.isActive

        // When
        dayCompletion.dismissBanner()
        runCurrent()

        // Then
        assertTrue(isWaitingWhileShown)
        assertTrue(closing.isCompleted)
        assertTrue(closing.await())
    }

    @Test
    fun `GIVEN a sheet already closed WHEN waiting for its close THEN does not wait forever`() = runTest {
        // Given
        prepareScenario(studySuggestionSettings = flowOf(dialogSettings))
        dayCompletion.present(completedDay)
        runCurrent()
        appBackStack.navigateBack()

        // When
        val hasCelebratedDay = withTimeoutOrNull(longerThanAnyWait) { dayCompletion.awaitClosed() }

        // Then
        assertEquals(true, hasCelebratedDay)
    }

    @Test
    fun `GIVEN a sheet that never opens WHEN waiting for its close THEN does not wait forever`() = runTest {
        // Given
        prepareScenario(
            studySuggestionSettings = flowOf(dialogSettings),
            isNavigationFollowed = false,
        )
        dayCompletion.present(completedDay)

        // When
        val hasCelebratedDay = withTimeoutOrNull(longerThanAnyWait) { dayCompletion.awaitClosed() }

        // Then
        assertNotNull(hasCelebratedDay)
    }

    private fun TestScope.prepareScenario(
        studySuggestionSettings: Flow<StudySuggestionSettingsModel>,
        completedDayForChapter: PlanDayLocationModel? = null,
        initialReadDays: Int = 3,
        isNavigationFollowed: Boolean = true,
    ) {
        val recordedLookups = mutableListOf<ChapterLocationModel>()
        lookedUpChapters = recordedLookups
        val recordedTriggers = mutableListOf<ReviewTrigger>()
        reviewTriggers = recordedTriggers
        navigator = Navigator()
        appBackStack = AppBackStack().apply { restore(listOf(MainNavRoute, readRoute)) }
        readDaysCount = MutableStateFlow(initialReadDays)
        readerScope = CoroutineScope(
            backgroundScope.coroutineContext + Job(parent = backgroundScope.coroutineContext[Job]),
        )
        dayCelebration = DayCelebration()
        dayCompletion = ReadDayCompletionFactory(
            navigator = navigator,
            appBackStack = appBackStack,
            getCompletedDayForChapter = { bookId, chapterNumber ->
                recordedLookups += ChapterLocationModel(
                    bookId = bookId,
                    chapterNumber = chapterNumber,
                )
                completedDayForChapter
            },
            observeStudySuggestionSettings = { studySuggestionSettings },
            reviewRequester = DayCompletionReviewRequester(
                appBackStack = appBackStack,
                observeReadDaysCount = { readDaysCount },
                requestReviewIfNeeded = { trigger -> recordedTriggers += trigger },
            ),
            dayCelebration = dayCelebration,
        ).create(readerScope)
        commands = mutableListOf<NavigationCommand>().also { collected ->
            if (isNavigationFollowed) {
                backgroundScope.launch {
                    appBackStack.follow(navigator.commands.onEach { command -> collected += command })
                }
            }
        }
        runCurrent()
    }
}
