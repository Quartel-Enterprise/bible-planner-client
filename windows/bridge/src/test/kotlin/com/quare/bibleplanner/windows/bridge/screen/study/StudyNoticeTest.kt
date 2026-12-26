package com.quare.bibleplanner.windows.bridge.screen.study

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class StudyNoticeTest {
    @Test
    fun `GIVEN every notice WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val notices = listOf(
            StudyNotice.Offline,
            StudyNotice.LimitReached,
            StudyNotice.Wait(count = 2),
        )

        // When
        val lines = notices.map { notice -> Json.encodeToString(StudyNotice.serializer(), notice) }

        // Then
        assertEquals(readContractLines("study-notices.jsonl"), lines)
    }
}
