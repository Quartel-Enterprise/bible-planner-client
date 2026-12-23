package com.quare.bibleplanner.core.readingreminder.domain.scheduler

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertTrue

internal class SilentReadingReminderSchedulerTest {
    private val scheduler = SilentReadingReminderScheduler()

    @Test
    fun `GIVEN a platform without a reminder WHEN the settings change THEN still stores the change`() = runTest {
        // Given
        var isStored = false

        // When
        scheduler.changeSettings { isStored = true }

        // Then
        assertTrue(isStored)
    }

    @Test
    fun `GIVEN a platform without a reminder WHEN the app opens THEN nothing happens`() = runTest {
        // Given
        val open = suspend { scheduler.onAppOpen() }

        // When
        val result = runCatching { open() }

        // Then
        assertTrue(result.isSuccess)
    }
}
