package com.quare.bibleplanner.core.plan.domain.usecase

import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.model.plan.WeekPlanModel
import com.quare.bibleplanner.core.plan.fake.day
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class ResolvePlanStatusUseCaseTest {
    private val today = LocalDate.parse("2026-03-10")
    private val useCase = ResolvePlanStatusUseCase()

    @Test
    fun `GIVEN no reads and today as the first day WHEN resolving THEN returns New`() {
        // Given
        val weeks = singleWeek(
            day(
                number = 1,
                isToday = true,
            ),
            day(number = 2),
            day(number = 3),
        )

        // When
        val status = useCase(
            weeks = weeks,
            today = today,
        )

        // Then
        assertEquals(PlanMode.New, status.mode)
        assertEquals(0, status.readDays)
        assertEquals(1, status.nextDay?.globalIndex)
    }

    @Test
    fun `GIVEN the next day equal to today WHEN resolving THEN returns OnTrack`() {
        // Given
        val weeks = singleWeek(
            day(
                number = 1,
                isRead = true,
            ),
            day(
                number = 2,
                isRead = true,
            ),
            day(
                number = 3,
                isRead = true,
            ),
            day(
                number = 4,
                isToday = true,
            ),
            day(number = 5),
        )

        // When
        val status = useCase(
            weeks = weeks,
            today = today,
        )

        // Then
        assertEquals(PlanMode.OnTrack, status.mode)
        assertEquals(3, status.readDays)
        assertEquals(4, status.nextDay?.globalIndex)
    }

    @Test
    fun `GIVEN reads through today and the next day tomorrow WHEN resolving THEN returns CaughtUp`() {
        // Given
        val weeks = singleWeek(
            day(
                number = 1,
                isRead = true,
            ),
            day(
                number = 2,
                isRead = true,
            ),
            day(
                number = 3,
                isToday = true,
                isRead = true,
            ),
            day(number = 4),
        )

        // When
        val status = useCase(
            weeks = weeks,
            today = today,
        )

        // Then
        assertEquals(PlanMode.CaughtUp, status.mode)
        assertEquals(4, status.nextDay?.globalIndex)
    }

    @Test
    fun `GIVEN reads past today WHEN resolving THEN returns Ahead with daysAhead`() {
        // Given
        val weeks = singleWeek(
            day(
                number = 1,
                isRead = true,
            ),
            day(
                number = 2,
                isRead = true,
            ),
            day(
                number = 3,
                isToday = true,
                isRead = true,
            ),
            day(
                number = 4,
                isRead = true,
            ),
            day(
                number = 5,
                isRead = true,
            ),
            day(number = 6),
        )

        // When
        val status = useCase(
            weeks = weeks,
            today = today,
        )

        // Then
        assertEquals(PlanMode.Ahead, status.mode)
        assertEquals(2, status.daysAhead)
        assertEquals(6, status.nextDay?.globalIndex)
    }

    @Test
    fun `GIVEN the next day before today WHEN resolving THEN returns Behind with daysBehind and lapse`() {
        // Given
        val weeks = singleWeek(
            day(
                number = 1,
                isRead = true,
            ),
            day(
                number = 2,
                isRead = true,
            ),
            day(number = 3),
            day(number = 4),
            day(
                number = 5,
                isToday = true,
            ),
        )

        // When
        val status = useCase(
            weeks = weeks,
            today = today,
        )

        // Then
        assertEquals(PlanMode.Behind, status.mode)
        assertEquals(2, status.daysBehind)
        assertEquals(3, status.daysSinceLastRead)
        assertEquals(3, status.nextDay?.globalIndex)
        assertEquals(5, status.todayDay?.globalIndex)
    }

    @Test
    fun `GIVEN a behind plan read on or past today WHEN resolving THEN has a null lapse`() {
        // Given
        val weeks = singleWeek(
            day(
                number = 1,
                isRead = true,
            ),
            day(number = 2),
            day(
                number = 3,
                isToday = true,
                isRead = true,
            ),
        )

        // When
        val status = useCase(
            weeks = weeks,
            today = today,
        )

        // Then
        assertEquals(PlanMode.Behind, status.mode)
        assertEquals(1, status.daysBehind)
        assertNull(status.daysSinceLastRead)
    }

    @Test
    fun `GIVEN all days read WHEN resolving THEN returns Done`() {
        // Given
        val weeks = singleWeek(
            day(
                number = 1,
                isRead = true,
            ),
            day(
                number = 2,
                isRead = true,
            ),
        )

        // When
        val status = useCase(
            weeks = weeks,
            today = today,
        )

        // Then
        assertEquals(PlanMode.Done, status.mode)
        assertNull(status.nextDay)
        assertEquals(0, status.shownStreakDays)
    }

    @Test
    fun `GIVEN several weeks WHEN resolving THEN the global index spans the weeks`() {
        // Given
        val weeks = listOf(
            WeekPlanModel(
                number = 1,
                days = (1..7).map {
                    day(
                        number = it,
                        isRead = true,
                    )
                },
            ),
            WeekPlanModel(
                number = 2,
                days = listOf(
                    day(
                        number = 1,
                        isToday = true,
                    ),
                ),
            ),
        ).withDates()

        // When
        val status = useCase(
            weeks = weeks,
            today = today,
        )

        // Then
        assertEquals(PlanMode.OnTrack, status.mode)
        assertEquals(8, status.nextDay?.globalIndex)
        assertEquals(8, status.todayDay?.globalIndex)
        assertEquals(8, status.totalDays)
    }

    @Test
    fun `GIVEN consecutive reads WHEN resolving THEN the streak counts them up to the first unread day`() {
        // Given
        val weeks = singleWeek(
            day(
                number = 1,
                isRead = true,
            ),
            day(
                number = 2,
                isRead = true,
            ),
            day(
                number = 3,
                isToday = true,
            ),
        )

        // When
        val status = useCase(
            weeks = weeks,
            today = today,
        )

        // Then
        assertEquals(2, status.streakDays)
    }

    @Test
    fun `GIVEN reads after a gap WHEN resolving THEN the streak ignores them`() {
        // Given
        val weeks = singleWeek(
            day(
                number = 1,
                isRead = true,
            ),
            day(number = 2),
            day(
                number = 3,
                isRead = true,
            ),
            day(
                number = 4,
                isRead = true,
            ),
        )

        // When
        val status = useCase(
            weeks = weeks,
            today = today,
        )

        // Then
        assertEquals(1, status.streakDays)
    }

    @Test
    fun `GIVEN reads up to today WHEN resolving THEN shows the streak`() {
        // Given
        val weeks = singleWeek(
            day(
                number = 1,
                isRead = true,
            ),
            day(
                number = 2,
                isRead = true,
            ),
            day(
                number = 3,
                isToday = true,
            ),
        )

        // When
        val status = useCase(
            weeks = weeks,
            today = today,
        )

        // Then
        assertEquals(2, status.shownStreakDays)
    }

    @Test
    fun `GIVEN the reader is behind today WHEN resolving THEN hides the streak but keeps counting it`() {
        // Given
        val weeks = singleWeek(
            day(
                number = 1,
                isRead = true,
            ),
            day(number = 2),
            day(
                number = 3,
                isToday = true,
            ),
        )

        // When
        val status = useCase(
            weeks = weeks,
            today = today,
        )

        // Then
        assertEquals(PlanMode.Behind, status.mode)
        assertEquals(0, status.shownStreakDays)
        assertEquals(1, status.streakDays)
    }

    @Test
    fun `GIVEN unread days and the plan ended yesterday WHEN resolving THEN returns Behind counting from today`() {
        // Given
        val weeks = datedWeeks(
            readDays = 12,
            startDate = LocalDate.parse("2026-02-24"),
        )

        // When
        val status = useCase(
            weeks = weeks,
            today = today,
        )

        // Then
        assertEquals(PlanMode.Behind, status.mode)
        assertEquals(13, status.nextDay?.globalIndex)
        assertEquals(2, status.daysBehind)
        assertEquals(3, status.daysSinceLastRead)
        assertEquals(0, status.daysAhead)
        assertEquals(0, status.shownStreakDays)
        assertEquals(12, status.streakDays)
        assertNull(status.todayDay)
    }

    @Test
    fun `GIVEN only the last day unread and the plan ended long ago WHEN resolving THEN keeps counting the days`() {
        // Given
        val weeks = datedWeeks(
            readDays = 13,
            startDate = LocalDate.parse("2026-01-25"),
        )

        // When
        val status = useCase(
            weeks = weeks,
            today = today,
        )

        // Then
        assertEquals(PlanMode.Behind, status.mode)
        assertEquals(31, status.daysBehind)
        assertEquals(32, status.daysSinceLastRead)
    }

    @Test
    fun `GIVEN nothing read and the plan ended WHEN resolving THEN returns Behind`() {
        // Given
        val weeks = datedWeeks(
            readDays = 0,
            startDate = LocalDate.parse("2026-02-24"),
        )

        // When
        val status = useCase(
            weeks = weeks,
            today = today,
        )

        // Then
        assertEquals(PlanMode.Behind, status.mode)
        assertEquals(14, status.daysBehind)
        assertNull(status.daysSinceLastRead)
    }

    @Test
    fun `GIVEN every day read and the plan ended WHEN resolving THEN returns Done`() {
        // Given
        val weeks = datedWeeks(
            readDays = 14,
            startDate = LocalDate.parse("2026-02-24"),
        )

        // When
        val status = useCase(
            weeks = weeks,
            today = today,
        )

        // Then
        assertEquals(PlanMode.Done, status.mode)
        assertEquals(0, status.daysBehind)
    }

    @Test
    fun `GIVEN days still marked with the today of an earlier date WHEN resolving THEN goes by the date`() {
        // Given
        val weeks = datedWeeks(
            readDays = 13,
            startDate = LocalDate.parse("2026-02-24"),
        ).map { week ->
            week.copy(days = week.days.map { day -> day.copy(isToday = week.number == 2 && day.number == 7) })
        }

        // When
        val status = useCase(
            weeks = weeks,
            today = today,
        )

        // Then
        assertEquals(PlanMode.Behind, status.mode)
        assertEquals(1, status.daysBehind)
        assertNull(status.todayDay)
    }

    @Test
    fun `GIVEN nothing read and days late WHEN resolving THEN has a null lapse`() {
        // Given
        val weeks = datedWeeks(
            readDays = 0,
            startDate = LocalDate.parse("2026-03-07"),
        )

        // When
        val status = useCase(
            weeks = weeks,
            today = today,
        )

        // Then
        assertEquals(PlanMode.Behind, status.mode)
        assertEquals(3, status.daysBehind)
        assertNull(status.daysSinceLastRead)
    }

    @Test
    fun `GIVEN a plan that starts tomorrow WHEN resolving THEN is not behind`() {
        // Given
        val startDate = LocalDate.parse("2026-03-11")

        // When
        val statuses = listOf(0, 2).map { readDays ->
            useCase(
                weeks = datedWeeks(
                    readDays = readDays,
                    startDate = startDate,
                ),
                today = today,
            )
        }

        // Then
        assertEquals(listOf(PlanMode.New, PlanMode.OnTrack), statuses.map { it.mode })
        assertEquals(listOf(0, 0), statuses.map { it.daysBehind })
        assertEquals(listOf(0, 2), statuses.map { it.shownStreakDays })
    }

    @Test
    fun `GIVEN a plan without a start date WHEN resolving THEN is not behind`() {
        // Given
        val readDaysOfPlans = listOf(0, 2)

        // When
        val statuses = readDaysOfPlans.map { readDays ->
            useCase(
                weeks = datedWeeks(
                    readDays = readDays,
                    startDate = null,
                ),
                today = today,
            )
        }

        // Then
        assertEquals(listOf(PlanMode.New, PlanMode.OnTrack), statuses.map { it.mode })
        assertEquals(listOf(0, 0), statuses.map { it.daysBehind })
        assertEquals(listOf(0, 2), statuses.map { it.shownStreakDays })
    }

    /** A plan of two weeks, planned from [startDate] on, with its first [readDays] days read. */
    private fun datedWeeks(
        readDays: Int,
        startDate: LocalDate?,
    ): List<WeekPlanModel> = (0..1).map { weekIndex ->
        WeekPlanModel(
            number = weekIndex + 1,
            days = (1..7).map { dayNumber ->
                val globalIndex = weekIndex * 7 + dayNumber
                val plannedReadDate = startDate?.plus(DatePeriod(days = globalIndex - 1))
                day(
                    number = dayNumber,
                    isRead = globalIndex <= readDays,
                    isToday = plannedReadDate == today,
                ).copy(plannedReadDate = plannedReadDate)
            },
        )
    }

    private fun singleWeek(vararg days: DayModel): List<WeekPlanModel> = listOf(
        WeekPlanModel(
            number = 1,
            days = days.toList(),
        ),
    ).withDates()

    /** Plans the days one after the other, so that the one marked as today falls on [today]; none when no day is. */
    private fun List<WeekPlanModel>.withDates(): List<WeekPlanModel> {
        val days = flatMap { it.days }
        val todayIndex = days.indexOfFirst { it.isToday }
        if (todayIndex < 0) return this
        val startDate = today.minus(DatePeriod(days = todayIndex))
        return map { week ->
            val daysBefore = takeWhile { it.number < week.number }.sumOf { it.days.size }
            week.copy(
                days = week.days.mapIndexed { index, day ->
                    day.copy(plannedReadDate = startDate.plus(DatePeriod(days = daysBefore + index)))
                },
            )
        }
    }
}
