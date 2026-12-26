package com.quare.bibleplanner.windows.bridge.screen.readingplan

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.PlanDayRef
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.model.plan.PlanStatus
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.plan.WeekPlanModel
import com.quare.bibleplanner.feature.readingplan.domain.model.PlanMotivationMessage
import com.quare.bibleplanner.feature.readingplan.domain.model.PlanMotivationMessage.Milestone
import com.quare.bibleplanner.feature.readingplan.domain.model.PlanMotivationMessage.Streak
import com.quare.bibleplanner.feature.readingplan.presentation.model.DayPlanPresentationModel
import com.quare.bibleplanner.feature.readingplan.presentation.model.ReadingPlanUiState
import com.quare.bibleplanner.feature.readingplan.presentation.model.WeekGroup
import com.quare.bibleplanner.feature.readingplan.presentation.model.WeekPlanPresentationModel
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

internal class ReadingPlanStateMapperTest {
    private val mapper = ReadingPlanStateMapper()

    @Test
    fun `GIVEN a loading plan WHEN mapping THEN keeps the selected plan and has nothing loaded`() {
        // Given
        val state = ReadingPlanUiState.Loading(
            selectedReadingPlan = ReadingPlanType.CHRONOLOGICAL,
            isShowingMenu = false,
            isShowingOrderMenu = false,
            scrollToWeekNumber = 0,
            scrollToWeekIsAutomatic = false,
            scrollToTop = false,
            isScrolledDown = false,
            isActiveRowVisible = false,
        )

        // When
        val mapped = mapper.map(state)

        // Then
        assertEquals(
            ReadingPlanState(
                plan = "CHRONOLOGICAL",
                loaded = null,
                scrollToWeekNumber = 0,
                scrollToWeekIsAutomatic = false,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a loaded plan WHEN mapping THEN gets the plan and its progress over every week`() {
        // Given
        val state = loadedState(
            weeks = listOf(
                week(
                    number = 1,
                    group = WeekGroup.Completed,
                    readDaysCount = 7,
                ),
                week(
                    number = 2,
                    group = WeekGroup.Current,
                    readDaysCount = 3,
                ),
            ),
        )

        // When
        val mapped = mapper.map(state)

        // Then
        assertEquals("BOOKS", mapped.plan)
        val loaded = assertNotNull(mapped.loaded)
        assertEquals(12.5f, loaded.progress)
        assertEquals(10, loaded.readDaysCount)
        assertEquals(14, loaded.totalDaysCount)
    }

    @Test
    fun `GIVEN weeks of every group in any order WHEN mapping THEN sections go current then upcoming then completed`() {
        // Given
        val state = loadedState(
            weeks = listOf(
                week(
                    number = 1,
                    group = WeekGroup.Completed,
                ),
                week(
                    number = 3,
                    group = WeekGroup.Upcoming,
                ),
                week(
                    number = 2,
                    group = WeekGroup.Current,
                ),
            ),
        )

        // When
        val sections = mapSections(state)

        // Then
        assertEquals(
            listOf(
                "Current" to listOf(2),
                "Upcoming" to listOf(3),
                "Completed" to listOf(1),
            ),
            sections.map { section -> section.group to section.weekNumbers },
        )
    }

    @Test
    fun `GIVEN groups without weeks WHEN mapping THEN they get no section`() {
        // Given
        val state = loadedState(weeks = weeks(1..1, WeekGroup.Upcoming))

        // When
        val sections = mapSections(state)

        // Then
        assertEquals(listOf("Upcoming"), sections.map(WeekSectionState::group))
    }

    @Test
    fun `GIVEN collapsed groups over the limit WHEN mapping THEN each shows two weeks and its total`() {
        // Given
        val state = loadedState(weeks = weeks(1..3, WeekGroup.Completed) + weeks(5..8, WeekGroup.Upcoming))

        // When
        val (upcoming, completed) = mapSections(state)

        // Then
        assertEquals(listOf(5, 6), upcoming.weekNumbers)
        assertEquals(4, upcoming.totalWeeks)
        assertEquals(false, upcoming.isExpanded)
        assertEquals(listOf(1, 2), completed.weekNumbers)
        assertEquals(3, completed.totalWeeks)
        assertEquals(false, completed.isExpanded)
    }

    @Test
    fun `GIVEN only upcoming expanded WHEN mapping THEN it shows every week and completed stays collapsed`() {
        // Given
        val state = loadedState(
            weeks = weeks(1..3, WeekGroup.Completed) + weeks(5..8, WeekGroup.Upcoming),
            upcomingExpanded = true,
        )

        // When
        val (upcoming, completed) = mapSections(state)

        // Then
        assertEquals((5..8).toList(), upcoming.weekNumbers)
        assertEquals(4, upcoming.totalWeeks)
        assertEquals(true, upcoming.isExpanded)
        assertEquals(listOf(1, 2), completed.weekNumbers)
        assertEquals(false, completed.isExpanded)
    }

    @Test
    fun `GIVEN only completed expanded WHEN mapping THEN it shows every week and upcoming stays collapsed`() {
        // Given
        val state = loadedState(
            weeks = weeks(1..3, WeekGroup.Completed) + weeks(5..8, WeekGroup.Upcoming),
            completedExpanded = true,
        )

        // When
        val (upcoming, completed) = mapSections(state)

        // Then
        assertEquals(listOf(5, 6), upcoming.weekNumbers)
        assertEquals(false, upcoming.isExpanded)
        assertEquals((1..3).toList(), completed.weekNumbers)
        assertEquals(3, completed.totalWeeks)
        assertEquals(true, completed.isExpanded)
    }

    @Test
    fun `GIVEN a group with as many weeks as it shows collapsed WHEN mapping THEN it has no total`() {
        // Given
        val state = loadedState(weeks = weeks(1..2, WeekGroup.Upcoming))

        // When
        val section = mapSections(state).single()

        // Then
        assertEquals(listOf(1, 2), section.weekNumbers)
        assertNull(section.totalWeeks)
    }

    @Test
    fun `GIVEN the other groups collapsed WHEN mapping THEN the current group is expanded with every week`() {
        // Given
        val state = loadedState(weeks = weeks(1..3, WeekGroup.Current))

        // When
        val section = mapSections(state).single()

        // Then
        assertEquals(true, section.isExpanded)
        assertEquals((1..3).toList(), section.weekNumbers)
    }

    @Test
    fun `GIVEN a week with days WHEN mapping THEN each value of the week and its days crosses`() {
        // Given
        val state = loadedState(
            weeks = listOf(
                week(
                    number = 4,
                    group = WeekGroup.Current,
                    readDaysCount = 1,
                    isExpanded = true,
                    days = listOf(
                        day(
                            number = 1,
                            isRead = true,
                            isOverdue = false,
                            plannedReadDate = LocalDate(
                                year = 2026,
                                month = 1,
                                day = 5,
                            ),
                            passages = listOf(
                                passage(
                                    bookId = BookId.GEN,
                                    chapterRanges = "1-3",
                                ),
                                passage(
                                    bookId = BookId.REV,
                                    chapterRanges = null,
                                ),
                            ),
                        ),
                        day(
                            number = 2,
                            isRead = false,
                            isOverdue = true,
                            plannedReadDate = null,
                            passages = emptyList(),
                        ),
                    ),
                ),
            ),
        )

        // When
        val week = mapSections(state).single().weeks.single()

        // Then
        assertEquals(
            WeekState(
                number = 4,
                readDaysCount = 1,
                totalDays = 7,
                isExpanded = true,
                days = listOf(
                    DayState(
                        number = 1,
                        globalIndex = 1,
                        isRead = true,
                        isToday = false,
                        isOverdue = false,
                        isActive = false,
                        isAccented = false,
                        shouldShowYear = true,
                        plannedReadDate = "2026-01-05",
                        passages = listOf(
                            PassageState(
                                bookId = "GEN",
                                chapterRanges = "1-3",
                            ),
                            PassageState(
                                bookId = "REV",
                                chapterRanges = null,
                            ),
                        ),
                    ),
                    DayState(
                        number = 2,
                        globalIndex = 2,
                        isRead = false,
                        isToday = false,
                        isOverdue = true,
                        isActive = false,
                        isAccented = false,
                        shouldShowYear = true,
                        plannedReadDate = null,
                        passages = emptyList(),
                    ),
                ),
            ),
            week,
        )
    }

    @Test
    fun `GIVEN days that differ in one flag WHEN mapping THEN each flag crosses as its own`() {
        // Given
        val state = loadedState(
            weeks = listOf(
                week(
                    number = 1,
                    group = WeekGroup.Current,
                    days = listOf(
                        day(
                            number = 1,
                            isToday = true,
                            shouldShowYear = false,
                        ),
                        day(
                            number = 2,
                            isActive = true,
                            shouldShowYear = false,
                        ),
                    ),
                ),
            ),
        )

        // When
        val (today, active) = mapSections(state)
            .single()
            .weeks
            .single()
            .days

        // Then
        assertEquals(listOf(true, false), listOf(today.isToday, today.isActive))
        assertEquals(listOf(false, true), listOf(active.isToday, active.isActive))
        assertEquals(false, today.shouldShowYear)
    }

    @Test
    fun `GIVEN a week to scroll to and a day to flash WHEN mapping THEN both requests cross`() {
        // Given
        val state = loadedState()

        // When
        val mapped = mapper.map(state)

        // Then
        assertEquals(3, mapped.scrollToWeekNumber)
        assertEquals(true, mapped.scrollToWeekIsAutomatic)
        assertEquals(9, mapped.loaded?.flashTargetGlobalIndex)
    }

    @Test
    fun `GIVEN a status with its days WHEN mapping THEN each value crosses`() {
        // Given
        val state = loadedState(
            planStatus = planStatus(
                mode = PlanMode.Behind,
                nextDay = dayRef(
                    weekNumber = 2,
                    dayNumber = 3,
                ),
                todayDay = dayRef(
                    weekNumber = 4,
                    dayNumber = 5,
                ),
            ),
        )

        // When
        val status = mapper.map(state).loaded?.status

        // Then
        assertEquals(
            PlanStatusState(
                mode = "Behind",
                nextDay = PlanDayRefState(
                    weekNumber = 2,
                    dayNumber = 3,
                    globalIndex = 100,
                    passages = emptyList(),
                    plannedReadDate = null,
                ),
                todayDay = PlanDayRefState(
                    weekNumber = 4,
                    dayNumber = 5,
                    globalIndex = 100,
                    passages = emptyList(),
                    plannedReadDate = null,
                ),
                totalDays = 365,
                shownStreakDays = 6,
                daysAhead = 7,
                daysBehind = 8,
                daysSinceLastRead = 4,
            ),
            status,
        )
    }

    @Test
    fun `GIVEN a status without days WHEN mapping THEN both days are null`() {
        // Given
        val state = loadedState(planStatus = planStatus(mode = PlanMode.Done))

        // When
        val status = assertNotNull(mapper.map(state).loaded).status

        // Then
        assertEquals("Done", status.mode)
        assertNull(status.nextDay)
        assertNull(status.todayDay)
    }

    @Test
    fun `GIVEN a message that names a book WHEN mapping THEN gets its key and the book`() {
        // Given
        val state = loadedState(motivationMessage = Milestone.BookCompleted(BookId.GEN))

        // When
        val motivation = mapper.map(state).loaded?.motivation

        // Then
        assertEquals(
            MotivationState(
                key = "milestone_book_completed",
                bookId = "GEN",
            ),
            motivation,
        )
    }

    @Test
    fun `GIVEN a message without a book WHEN mapping THEN gets its key alone`() {
        // Given
        val state = loadedState(motivationMessage = Streak.Day7)

        // When
        val motivation = mapper.map(state).loaded?.motivation

        // Then
        assertEquals(
            MotivationState(
                key = "streak_7",
                bookId = null,
            ),
            motivation,
        )
    }

    private val WeekSectionState.weekNumbers: List<Int>
        get() = weeks.map(WeekState::number)

    private fun mapSections(state: ReadingPlanUiState): List<WeekSectionState> =
        assertNotNull(mapper.map(state).loaded).sections

    private fun loadedState(
        weeks: List<WeekPlanPresentationModel> = emptyList(),
        upcomingExpanded: Boolean = false,
        completedExpanded: Boolean = false,
        motivationMessage: PlanMotivationMessage = Streak.Day1,
        planStatus: PlanStatus = planStatus(mode = PlanMode.OnTrack),
    ): ReadingPlanUiState.Loaded = ReadingPlanUiState.Loaded(
        weekPlans = weeks,
        progress = 12.5f,
        motivationMessage = motivationMessage,
        planStatus = planStatus,
        upcomingExpanded = upcomingExpanded,
        completedExpanded = completedExpanded,
        flashTargetGlobalIndex = 9,
        selectedReadingPlan = ReadingPlanType.BOOKS,
        isShowingMenu = false,
        isShowingOrderMenu = false,
        scrollToWeekNumber = 3,
        scrollToWeekIsAutomatic = true,
        scrollToTop = false,
        isScrolledDown = false,
        isActiveRowVisible = false,
    )

    private fun weeks(
        numbers: IntRange,
        group: WeekGroup,
    ): List<WeekPlanPresentationModel> = numbers.map { number ->
        week(
            number = number,
            group = group,
        )
    }

    private fun week(
        number: Int,
        group: WeekGroup,
        readDaysCount: Int = 0,
        isExpanded: Boolean = false,
        days: List<DayPlanPresentationModel> = emptyList(),
    ): WeekPlanPresentationModel = WeekPlanPresentationModel(
        weekPlan = WeekPlanModel(
            number = number,
            days = days.map(DayPlanPresentationModel::day),
        ),
        dayPlans = days,
        group = group,
        isExpanded = isExpanded,
        readDaysCount = readDaysCount,
        totalDays = 7,
    )

    private fun day(
        number: Int,
        isRead: Boolean = false,
        isToday: Boolean = false,
        isOverdue: Boolean = false,
        isActive: Boolean = false,
        shouldShowYear: Boolean = true,
        plannedReadDate: LocalDate? = null,
        passages: List<PassageModel> = emptyList(),
    ): DayPlanPresentationModel = DayPlanPresentationModel(
        day = DayModel(
            number = number,
            passages = passages,
            isRead = isRead,
            totalVerses = 10,
            readVerses = 0,
            readTimestamp = null,
            plannedReadDate = plannedReadDate,
            notes = null,
            isToday = isToday,
        ),
        globalDayIndex = number,
        shouldShowYear = shouldShowYear,
        isNextToRead = false,
        isOverdue = isOverdue,
        isActive = isActive,
        isAccented = false,
    )

    private fun passage(
        bookId: BookId,
        chapterRanges: String?,
    ): PassageModel = PassageModel(
        bookId = bookId,
        chapters = emptyList(),
        isRead = false,
        chapterRanges = chapterRanges,
    )

    private fun planStatus(
        mode: PlanMode,
        nextDay: PlanDayRef? = null,
        todayDay: PlanDayRef? = null,
    ): PlanStatus = PlanStatus(
        mode = mode,
        nextDay = nextDay,
        todayDay = todayDay,
        totalDays = 365,
        readDays = 20,
        streakDays = 9,
        shownStreakDays = 6,
        daysAhead = 7,
        daysBehind = 8,
        daysSinceLastRead = 4,
    )

    private fun dayRef(
        weekNumber: Int,
        dayNumber: Int,
    ): PlanDayRef = PlanDayRef(
        weekNumber = weekNumber,
        dayNumber = dayNumber,
        globalIndex = 100,
        passages = emptyList(),
        plannedReadDate = null,
    )
}
