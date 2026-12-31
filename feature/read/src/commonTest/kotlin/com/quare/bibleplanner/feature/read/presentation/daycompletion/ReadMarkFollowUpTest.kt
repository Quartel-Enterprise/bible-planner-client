package com.quare.bibleplanner.feature.read.presentation.daycompletion

import com.quare.bibleplanner.core.covers.testing.FakeBookFinales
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
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.preferences.studysuggestion.domain.model.StudySuggestionMode
import com.quare.bibleplanner.core.preferences.studysuggestion.domain.model.StudySuggestionSettingsModel
import com.quare.bibleplanner.core.review.domain.DayCelebration
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class ReadMarkFollowUpTest {
    private val chapter = ChapterLocationModel(
        bookId = BookId.JON,
        chapterNumber = 4,
    )
    private val previousChapter = ChapterLocationModel(
        bookId = BookId.JON,
        chapterNumber = 3,
    )
    private val completedDay = PlanDayLocationModel(
        weekNumber = 1,
        dayNumber = 2,
        readingPlanType = ReadingPlanType.CHRONOLOGICAL,
    )
    private val openSheetCommand: NavigationCommand = NavigationCommand.Navigate(
        DayReadingCompleteNavRoute(
            dayNumber = 2,
            weekNumber = 1,
            readingPlanType = "CHRONOLOGICAL",
        ),
    )
    private val dayStudyRoute = DayStudyNavRoute(
        dayNumber = 2,
        weekNumber = 1,
        readingPlanType = "CHRONOLOGICAL",
    )
    private val readRoute = ReadNavRoute(
        bookId = "JON",
        chapterNumber = 4,
        isChapterRead = false,
        isFromBookDetails = false,
        targetVerseNumbers = emptyList(),
    )
    private val bannerSettings = StudySuggestionSettingsModel(
        isEnabled = true,
        mode = StudySuggestionMode.BANNER,
    )
    private val disabledSettings = StudySuggestionSettingsModel(
        isEnabled = false,
        mode = StudySuggestionMode.DIALOG,
    )

    private lateinit var followUps: ReadMarkFollowUps
    private lateinit var bookFinales: FakeBookFinales
    private lateinit var dayCompletion: ReadDayCompletion
    private lateinit var navigator: Navigator
    private lateinit var appBackStack: AppBackStack
    private lateinit var commands: List<NavigationCommand>
    private lateinit var lookedUpChapters: List<ChapterLocationModel>
    private var loginNudgeRequests = 0

    @Test
    fun `GIVEN no finale shows WHEN tapping the chapter that ends a day THEN celebrates it before the save`() =
        runTest {
            // Given
            prepareScenario()

            // When
            startFollowUp(completedDay = completedDay)
            runCurrent()

            // Then
            assertEquals(listOf(openSheetCommand), commands)
        }

    @Test
    fun `GIVEN a day celebrated on the tap WHEN the chapter is saved THEN neither repeats it nor looks it up`() =
        runTest {
            // Given
            prepareScenario(completedDayForChapter = completedDay)
            val followUp = startFollowUp(completedDay = completedDay)
            runCurrent()

            // When
            markAndPresent(followUp)

            // Then
            assertEquals(listOf(openSheetCommand), commands)
            assertTrue(lookedUpChapters.isEmpty())
        }

    @Test
    fun `GIVEN finales show WHEN tapping the chapter that ends a day THEN the day waits for the save`() = runTest {
        // Given
        prepareScenario(areFinalesShown = true)
        val saveGate = CompletableDeferred<Unit>()

        // When
        val followUp = startFollowUp(completedDay = completedDay)
        backgroundScope.launch {
            followUp.mark {
                saveGate.await()
                true
            }
            followUp.present()
        }
        runCurrent()

        // Then
        assertTrue(commands.isEmpty())
    }

    @Test
    fun `GIVEN a finale on screen WHEN the chapter also ended a day THEN neither the day nor the nudge comes up`() =
        runTest {
            // Given
            prepareScenario(areFinalesShown = true)
            bookFinales.presentationGate = CompletableDeferred()
            val followUp = startFollowUp(completedDay = completedDay)

            // When
            markAndPresent(followUp)

            // Then
            assertEquals(1, bookFinales.presentedBooks.size)
            assertTrue(commands.isEmpty())
            assertEquals(0, loginNudgeRequests)
        }

    @Test
    fun `GIVEN a finale on screen WHEN it is over THEN the day opens and the nudge still waits`() = runTest {
        // Given
        prepareScenario(areFinalesShown = true)
        val finaleGate = CompletableDeferred<Unit>()
        bookFinales.presentationGate = finaleGate
        markAndPresent(startFollowUp(completedDay = completedDay))

        // When
        finaleGate.complete(Unit)
        runCurrent()

        // Then
        assertEquals(listOf(openSheetCommand), commands)
        assertEquals(0, loginNudgeRequests)
    }

    @Test
    fun `GIVEN a day that ends with the book WHEN the person opened another screen THEN nothing comes up there`() =
        runTest {
            // Given
            prepareScenario(areFinalesShown = true)
            bookFinales.hasMovedOn = true
            val followUp = startFollowUp(completedDay = completedDay)

            // When
            markAndPresent(followUp)

            // Then
            assertTrue(commands.isEmpty())
            assertEquals(0, loginNudgeRequests)
        }

    @Test
    fun `GIVEN a mark that finishes a book WHEN following it up THEN presents the finale of that book`() = runTest {
        // Given
        prepareScenario(areFinalesShown = true)
        bookFinales.booksFinishedByMark = listOf(BookId.JON)
        val followUp = startFollowUp(completedDay = null)

        // When
        markAndPresent(followUp)

        // Then
        assertEquals(listOf(listOf(BookId.JON)), bookFinales.presentedBooks)
    }

    @Test
    fun `GIVEN a day the tap did not know of WHEN the finale is on screen THEN does not look the chapter up yet`() =
        runTest {
            // Given
            prepareScenario(
                areFinalesShown = true,
                completedDayForChapter = completedDay,
            )
            bookFinales.presentationGate = CompletableDeferred()
            val followUp = startFollowUp(completedDay = null)

            // When
            markAndPresent(followUp)

            // Then
            assertTrue(lookedUpChapters.isEmpty())
        }

    @Test
    fun `GIVEN a day the tap did not know of WHEN the finale is over THEN looks the chapter up and celebrates it`() =
        runTest {
            // Given
            prepareScenario(
                areFinalesShown = true,
                completedDayForChapter = completedDay,
            )
            val finaleGate = CompletableDeferred<Unit>()
            bookFinales.presentationGate = finaleGate
            markAndPresent(startFollowUp(completedDay = null))

            // When
            finaleGate.complete(Unit)
            runCurrent()

            // Then
            assertEquals(listOf(chapter), lookedUpChapters)
            assertEquals(listOf(openSheetCommand), commands)
        }

    @Test
    fun `GIVEN a chapter of a completed day WHEN unmarking it THEN celebrates nothing and asks for the nudge`() =
        runTest {
            // Given
            prepareScenario(completedDayForChapter = completedDay)
            val followUp = startFollowUp(completedDay = null)

            // When
            markAndPresent(
                followUp = followUp,
                isRead = false,
            )

            // Then
            assertFalse(followUp.isRead)
            assertTrue(lookedUpChapters.isEmpty())
            assertTrue(commands.isEmpty())
            assertEquals(1, loginNudgeRequests)
        }

    @Test
    fun `GIVEN a day waiting for the save WHEN the save leaves the chapter unread THEN does not celebrate it`() =
        runTest {
            // Given
            prepareScenario(areFinalesShown = true)
            val followUp = startFollowUp(completedDay = completedDay)

            // When
            markAndPresent(
                followUp = followUp,
                isRead = false,
            )

            // Then
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN a chapter that ends no day WHEN marking it THEN asks for the nudge right away`() = runTest {
        // Given
        prepareScenario()
        val followUp = startFollowUp(completedDay = null)

        // When
        markAndPresent(followUp)

        // Then
        assertTrue(followUp.isRead)
        assertEquals(1, loginNudgeRequests)
    }

    @Test
    fun `GIVEN the study suggestion off WHEN marking the chapter that ends a day THEN asks for the nudge right away`() =
        runTest {
            // Given
            prepareScenario(settings = disabledSettings)
            val followUp = startFollowUp(completedDay = completedDay)

            // When
            markAndPresent(followUp)

            // Then
            assertEquals(1, loginNudgeRequests)
        }

    @Test
    fun `GIVEN the sheet of the day open WHEN it closes over the reader THEN asks for the nudge only then`() = runTest {
        // Given
        prepareScenario()
        markAndPresent(startFollowUp(completedDay = completedDay))
        val requestsWhileOpen = loginNudgeRequests

        // When
        appBackStack.navigateBack()
        runCurrent()

        // Then
        assertEquals(0, requestsWhileOpen)
        assertEquals(1, loginNudgeRequests)
    }

    @Test
    fun `GIVEN the banner of the day shown WHEN dismissing it THEN asks for the nudge only then`() = runTest {
        // Given
        prepareScenario(settings = bannerSettings)
        markAndPresent(startFollowUp(completedDay = completedDay))
        val requestsWhileShown = loginNudgeRequests

        // When
        dayCompletion.dismissBanner()
        runCurrent()

        // Then
        assertEquals(0, requestsWhileShown)
        assertEquals(1, loginNudgeRequests)
    }

    @Test
    fun `GIVEN the sheet of the day open WHEN it leads to the study THEN asks for no nudge`() = runTest {
        // Given
        prepareScenario()
        markAndPresent(startFollowUp(completedDay = completedDay))

        // When
        navigator.navigateReplacingTop(dayStudyRoute)
        runCurrent()

        // Then
        assertEquals(dayStudyRoute, appBackStack.entries.value.last())
        assertEquals(0, loginNudgeRequests)
    }

    @Test
    fun `GIVEN the banner of the day shown WHEN it leads to the study THEN asks for no nudge`() = runTest {
        // Given
        prepareScenario(settings = bannerSettings)
        markAndPresent(startFollowUp(completedDay = completedDay))

        // When
        navigator.navigate(dayStudyRoute)
        runCurrent()
        dayCompletion.dismissBanner()
        runCurrent()

        // Then
        assertNull(dayCompletion.banner.value)
        assertEquals(0, loginNudgeRequests)
    }

    @Test
    fun `GIVEN a sheet closed before the chapter was saved WHEN the save ends THEN still asks for the nudge`() =
        runTest {
            // Given
            prepareScenario()
            val followUp = startFollowUp(completedDay = completedDay)
            runCurrent()
            appBackStack.navigateBack()

            // When
            followUp.mark { true }
            followUp.present()

            // Then
            assertEquals(1, loginNudgeRequests)
        }

    @Test
    fun `GIVEN two marks being saved WHEN the second one opened the sheet THEN one nudge waits for it to close`() =
        runTest {
            // Given
            prepareScenario()
            val firstMark = startFollowUp(
                completedDay = null,
                markedChapter = previousChapter,
            )
            val markThatEndsTheDay = startFollowUp(completedDay = completedDay)
            runCurrent()

            // When
            markAndPresent(firstMark)
            markAndPresent(markThatEndsTheDay)
            val nudgesOverTheSheet = loginNudgeRequests
            appBackStack.navigateBack()
            runCurrent()

            // Then
            assertEquals(openSheetCommand, commands.single())
            assertEquals(0 to 1, nudgesOverTheSheet to loginNudgeRequests)
        }

    private fun startFollowUp(
        completedDay: PlanDayLocationModel?,
        markedChapter: ChapterLocationModel = chapter,
    ): ReadMarkFollowUp = followUps.start(
        chapter = markedChapter,
        completedDay = completedDay,
        dayCompletion = dayCompletion,
    )

    private fun TestScope.markAndPresent(
        followUp: ReadMarkFollowUp,
        isRead: Boolean = true,
    ) {
        backgroundScope.launch {
            followUp.mark { isRead }
            followUp.present()
        }
        runCurrent()
    }

    private fun TestScope.prepareScenario(
        areFinalesShown: Boolean = false,
        completedDayForChapter: PlanDayLocationModel? = null,
        settings: StudySuggestionSettingsModel = StudySuggestionSettingsModel(
            isEnabled = true,
            mode = StudySuggestionMode.DIALOG,
        ),
    ) {
        val recordedLookups = mutableListOf<ChapterLocationModel>()
        lookedUpChapters = recordedLookups
        navigator = Navigator()
        appBackStack = AppBackStack().apply { restore(listOf(MainNavRoute, readRoute)) }
        bookFinales = FakeBookFinales(areShown = areFinalesShown)
        followUps = ReadMarkFollowUps(
            bookFinales = bookFinales,
            requestLoginNudgeIfNeeded = { loginNudgeRequests++ },
            appBackStack = appBackStack,
        )
        dayCompletion = ReadDayCompletionFactory(
            navigator = navigator,
            appBackStack = appBackStack,
            getCompletedDayForChapter = { bookId, chapterNumber ->
                val lookedUpChapter = ChapterLocationModel(
                    bookId = bookId,
                    chapterNumber = chapterNumber,
                )
                recordedLookups += lookedUpChapter
                completedDayForChapter
            },
            observeStudySuggestionSettings = { flowOf(settings) },
            reviewRequester = DayCompletionReviewRequester(
                appBackStack = appBackStack,
                observeReadDaysCount = { MutableStateFlow(0) },
                requestReviewIfNeeded = {},
            ),
            dayCelebration = DayCelebration(),
        ).create(backgroundScope)
        commands = mutableListOf<NavigationCommand>().also { collected ->
            backgroundScope.launch {
                appBackStack.follow(navigator.commands.onEach { command -> collected += command })
            }
        }
        runCurrent()
    }
}
