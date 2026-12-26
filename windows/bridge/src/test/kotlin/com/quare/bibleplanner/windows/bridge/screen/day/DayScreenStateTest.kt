package com.quare.bibleplanner.windows.bridge.screen.day

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class DayScreenStateTest {
    @Test
    fun `GIVEN a loaded day WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = DayScreenState(
            loaded = LoadedDayState(
                dayIndex = 9,
                weekNumber = 2,
                isRead = true,
                plannedReadDate = "2026-12-25",
                readDate = "2026-12-26T07:05",
                completedPassagesCount = 1,
                totalPassagesCount = 2,
                notes = "A note",
                passages = listOf(
                    PassageRowState(
                        bookId = "GEN",
                        chapterNumber = 3,
                        startVerse = 1,
                        endVerse = 17,
                        isRead = true,
                    ),
                    PassageRowState(
                        bookId = "OBA",
                        chapterNumber = null,
                        startVerse = null,
                        endVerse = null,
                        isRead = false,
                    ),
                ),
                datePicker = DatePickerState(
                    initialDate = "2026-12-26",
                    initialHour = 7,
                    initialMinute = 5,
                    latestDate = "2026-12-27",
                ),
            ),
        )

        // When
        val json = Json.encodeToString(DayScreenState.serializer(), state)

        // Then
        assertEquals(readContractLines("day-state.json").single(), json)
    }
}
