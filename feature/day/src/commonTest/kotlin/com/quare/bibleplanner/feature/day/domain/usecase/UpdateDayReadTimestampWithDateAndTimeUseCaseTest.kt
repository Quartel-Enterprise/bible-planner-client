package com.quare.bibleplanner.feature.day.domain.usecase

import com.quare.bibleplanner.core.date.GetFinalTimestampAfterEditionUseCase
import com.quare.bibleplanner.core.date.toTimestampIn
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.plan.testing.FakeDayRepository
import com.quare.bibleplanner.core.plan.testing.ReadStatusUpdate
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZoneContext
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class UpdateDayReadTimestampWithDateAndTimeUseCaseTest {
    private val newYork = TimeZoneContext.System.get("America/New_York")
    private lateinit var useCase: UpdateDayReadTimestampWithDateAndTimeUseCase
    private lateinit var dayRepository: FakeDayRepository

    @BeforeTest
    fun setUp() {
        dayRepository = FakeDayRepository(
            day = null,
            daysWithNotesCount = 0,
        )
        useCase = UpdateDayReadTimestampWithDateAndTimeUseCase(
            getFinalTimestampAfterEdition = GetFinalTimestampAfterEditionUseCase { newYork },
            updateDayReadTimestamp = UpdateDayReadTimestampUseCase(dayRepository),
        )
    }

    @Test
    fun `GIVEN a date and a time of day WHEN updating THEN marks the day read at that local moment`() = runTest {
        // Given
        val date = LocalDate(
            year = 2026,
            month = 3,
            day = 14,
        )
        val expectedTimestamp = LocalDateTime(
            date = date,
            time = LocalTime(
                hour = 9,
                minute = 30,
            ),
        ).toTimestampIn(newYork)

        // When
        useCase(
            weekNumber = 4,
            dayNumber = 2,
            readingPlanType = ReadingPlanType.CHRONOLOGICAL,
            selectedLocalDate = date,
            timeOfDay = LocalTime(
                hour = 9,
                minute = 30,
            ),
        )

        // Then
        assertEquals(
            listOf(
                ReadStatusUpdate(
                    weekNumber = 4,
                    dayNumber = 2,
                    readingPlanType = ReadingPlanType.CHRONOLOGICAL,
                    isRead = true,
                    readTimestamp = expectedTimestamp,
                ),
            ),
            dayRepository.readStatusUpdates,
        )
    }
}
