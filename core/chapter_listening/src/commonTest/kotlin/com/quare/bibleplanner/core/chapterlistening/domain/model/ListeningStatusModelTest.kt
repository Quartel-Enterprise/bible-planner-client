package com.quare.bibleplanner.core.chapterlistening.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

internal class ListeningStatusModelTest {
    @Test
    fun `GIVEN each status WHEN checking it THEN only the chapters that could not be loaded are unavailable`() {
        // Given
        val statuses = ListeningStatusModel.entries

        // When
        val unavailable = statuses.filter(ListeningStatusModel::isUnavailable).toSet()

        // Then
        assertEquals(
            setOf(
                ListeningStatusModel.NEEDS_CONNECTION,
                ListeningStatusModel.NEEDS_SIGN_IN,
                ListeningStatusModel.VERSION_UNAVAILABLE,
                ListeningStatusModel.AUDIO_UNAVAILABLE,
                ListeningStatusModel.NARRATION_PAUSED,
                ListeningStatusModel.LIMIT_REACHED,
            ),
            unavailable,
        )
    }
}
