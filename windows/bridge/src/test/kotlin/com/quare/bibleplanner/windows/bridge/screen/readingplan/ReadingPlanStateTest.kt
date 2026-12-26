package com.quare.bibleplanner.windows.bridge.screen.readingplan

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ReadingPlanStateTest {
    @Test
    fun `GIVEN a loaded plan WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val dayRef = PlanDayRefState(
            weekNumber = 1,
            dayNumber = 2,
            globalIndex = 2,
            passages = emptyList(),
            plannedReadDate = "2026-12-26",
        )
        val state = ReadingPlanState(
            plan = "BOOKS",
            loaded = ReadingPlanLoadedState(
                progress = 1.5f,
                readDaysCount = 1,
                totalDaysCount = 364,
                motivation = MotivationState(
                    key = "streak_1",
                    bookId = null,
                ),
                status = PlanStatusState(
                    mode = "OnTrack",
                    nextDay = dayRef,
                    todayDay = null,
                    totalDays = 364,
                    shownStreakDays = 1,
                    daysAhead = 0,
                    daysBehind = 0,
                    daysSinceLastRead = null,
                ),
                sections = listOf(
                    WeekSectionState(
                        group = "Current",
                        weeks = listOf(
                            WeekState(
                                number = 1,
                                readDaysCount = 1,
                                totalDays = 7,
                                isExpanded = true,
                                days = listOf(
                                    DayState(
                                        number = 1,
                                        globalIndex = 1,
                                        isRead = true,
                                        isToday = true,
                                        isOverdue = false,
                                        isActive = false,
                                        isAccented = false,
                                        shouldShowYear = false,
                                        plannedReadDate = "2026-12-25",
                                        passages = listOf(
                                            PassageState(
                                                bookId = "GEN",
                                                chapterRanges = "1-3",
                                            ),
                                        ),
                                    ),
                                ),
                            ),
                        ),
                        totalWeeks = null,
                        isExpanded = true,
                    ),
                ),
                flashTargetGlobalIndex = 0,
            ),
            scrollToWeekNumber = 2,
            scrollToWeekIsAutomatic = true,
        )

        // When
        val json = Json.encodeToString(ReadingPlanState.serializer(), state)

        // Then
        assertEquals(
            readContractLines("reading-plan-state.json").single(),
            json,
        )
    }
}
