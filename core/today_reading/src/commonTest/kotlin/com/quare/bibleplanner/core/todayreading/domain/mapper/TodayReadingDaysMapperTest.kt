package com.quare.bibleplanner.core.todayreading.domain.mapper

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.plan.domain.usecase.ResolvePlanStatusUseCase
import com.quare.bibleplanner.core.plan.testing.chaptersPassage
import com.quare.bibleplanner.core.plan.testing.planDay
import com.quare.bibleplanner.core.plan.testing.week
import com.quare.bibleplanner.core.todayreading.domain.model.SelectedPlanModel
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingDayModel
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingModel
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals

/** The plan has four days, each with the Genesis chapter of its number, and its first one is planned for January 30. */
internal class TodayReadingDaysMapperTest {
    private val planStart = LocalDate.parse("2026-01-30")
    private val resolvePlanStatus = ResolvePlanStatusUseCase()

    private lateinit var mapper: TodayReadingDaysMapper

    @Test
    fun `GIVEN the end of a month WHEN mapping THEN answers today and the six days after it`() {
        // Given
        prepareScenario()

        // When
        val days = mapper.map(plan())

        // Then
        assertEquals(
            listOf(
                "2026-01-30",
                "2026-01-31",
                "2026-02-01",
                "2026-02-02",
                "2026-02-03",
                "2026-02-04",
                "2026-02-05",
            ),
            days.map { day -> day.date.toString() },
        )
    }

    @Test
    fun `GIVEN the reading of today done WHEN mapping THEN the next one is due from tomorrow on`() {
        // Given
        prepareScenario()

        // When
        val days = mapper.map(plan(readDays = 1))

        // Then
        assertEquals(
            listOf("up to date, next 2") + List(6) { "due 2" },
            days.map(::describe),
        )
    }

    // The app may have been closed since the plan was resolved, with another day as its today.
    @Test
    fun `GIVEN a plan resolved on an earlier date WHEN mapping THEN goes by the date of today`() {
        // Given
        prepareScenario(today = LocalDate.parse("2026-01-31"))
        val plan = plan(
            readDays = 1,
            resolvedOn = planStart,
        )

        // When
        val days = mapper.map(plan)

        // Then
        assertEquals(LocalDate.parse("2026-01-31"), days.first().date)
        assertEquals(
            List(7) { "due 2" },
            days.map(::describe),
        )
    }

    @Test
    fun `GIVEN a plan without a start date WHEN mapping THEN its first unread day is due on every day`() {
        // Given
        prepareScenario()

        // When
        val days = mapper.map(
            plan(
                readDays = 1,
                startDate = null,
            ),
        )

        // Then
        assertEquals(
            List(7) { "due 2" },
            days.map(::describe),
        )
    }

    @Test
    fun `GIVEN a quarter of the plan read WHEN mapping THEN every day has that progress`() {
        // Given
        prepareScenario()

        // When
        val days = mapper.map(plan(readDays = 1))

        // Then
        assertEquals(
            List(7) { 0.25 },
            days.map { day -> day.planProgress },
        )
    }

    @Test
    fun `GIVEN a finished plan WHEN mapping THEN every day is done with full progress`() {
        // Given
        prepareScenario()

        // When
        val days = mapper.map(plan(readDays = PLAN_DAYS))

        // Then
        assertEquals(
            List(7) { "done" to 1.0 },
            days.map { day -> describe(day) to day.planProgress },
        )
    }

    @Test
    fun `GIVEN an empty plan WHEN mapping THEN every day has progress 0`() {
        // Given
        prepareScenario()
        val plan = SelectedPlanModel(
            readingPlanType = ReadingPlanType.CHRONOLOGICAL,
            weeks = emptyList(),
            status = resolvePlanStatus(
                weeks = emptyList(),
                today = planStart,
            ),
        )

        // When
        val days = mapper.map(plan)

        // Then
        assertEquals(
            List(7) { 0.0 },
            days.map { day -> day.planProgress },
        )
    }

    private fun describe(day: TodayReadingDayModel): String = when (val reading = day.reading) {
        is TodayReadingModel.Due -> "due ${reading.dayIndex}"
        is TodayReadingModel.UpToDate -> "up to date, next ${reading.nextDayIndex}"
        is TodayReadingModel.PlanDone -> "done"
    }

    private fun plan(
        readDays: Int = 0,
        startDate: LocalDate? = planStart,
        resolvedOn: LocalDate = planStart,
    ): SelectedPlanModel {
        val weeks = listOf(
            week(
                number = 1,
                days = (1..PLAN_DAYS).map { number ->
                    val plannedReadDate = startDate?.plus(DatePeriod(days = number - 1))
                    planDay(
                        number = number,
                        passages = listOf(
                            chaptersPassage(
                                bookId = BookId.GEN,
                                chapterNumbers = number..number,
                            ),
                        ),
                    ).copy(
                        isRead = number <= readDays,
                        plannedReadDate = plannedReadDate,
                        isToday = plannedReadDate == resolvedOn,
                    )
                },
            ),
        )
        return SelectedPlanModel(
            readingPlanType = ReadingPlanType.CHRONOLOGICAL,
            weeks = weeks,
            status = resolvePlanStatus(
                weeks = weeks,
                today = resolvedOn,
            ),
        )
    }

    private fun prepareScenario(today: LocalDate = planStart) {
        mapper = TodayReadingDaysMapper(
            resolvePlanStatus = resolvePlanStatus,
            getToday = { today },
        )
    }

    private companion object {
        const val PLAN_DAYS = 4
    }
}
