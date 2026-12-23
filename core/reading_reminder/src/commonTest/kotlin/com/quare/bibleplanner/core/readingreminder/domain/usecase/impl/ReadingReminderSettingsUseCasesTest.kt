package com.quare.bibleplanner.core.readingreminder.domain.usecase.impl

import androidx.datastore.preferences.core.emptyPreferences
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import com.quare.bibleplanner.core.readingreminder.data.repository.ReadingReminderRepositoryImpl
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderSettingsModel
import com.quare.bibleplanner.core.readingreminder.fake.FakeReadingReminderScheduler
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalTime
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ReadingReminderSettingsUseCasesTest {
    private val defaultTime = LocalTime(
        hour = 7,
        minute = 0,
    )
    private val eveningTime = LocalTime(
        hour = 20,
        minute = 30,
    )
    private lateinit var scheduler: FakeReadingReminderScheduler
    private lateinit var observeSettings: ObserveReadingReminderSettingsUseCase
    private lateinit var setEnabled: SetReadingReminderEnabledUseCase
    private lateinit var setTime: SetReadingReminderTimeUseCase

    @Test
    fun `GIVEN the reminder off WHEN turning it on THEN schedules it with the stored change`() = runTest {
        // When
        setEnabled(true)

        // Then
        assertEquals(
            listOf(
                ReadingReminderSettingsModel(
                    isEnabled = true,
                    time = defaultTime,
                ),
            ),
            scheduler.scheduledSettings,
        )
    }

    @Test
    fun `GIVEN the reminder on WHEN turning it off THEN tells the scheduler it is off`() = runTest {
        // Given
        setEnabled(true)

        // When
        setEnabled(false)

        // Then
        assertEquals(
            ReadingReminderSettingsModel(
                isEnabled = false,
                time = defaultTime,
            ),
            scheduler.scheduledSettings.last(),
        )
    }

    @Test
    fun `GIVEN the reminder on WHEN choosing another time THEN schedules it with the stored time`() = runTest {
        // Given
        setEnabled(true)

        // When
        setTime(eveningTime)

        // Then
        assertEquals(
            ReadingReminderSettingsModel(
                isEnabled = true,
                time = eveningTime,
            ),
            scheduler.scheduledSettings.last(),
        )
    }

    @Test
    fun `GIVEN the reminder on at a chosen time WHEN observing the settings THEN reports both`() = runTest {
        // Given
        setEnabled(true)
        setTime(eveningTime)

        // When
        val settings = observeSettings().first()

        // Then
        assertEquals(
            ReadingReminderSettingsModel(
                isEnabled = true,
                time = eveningTime,
            ),
            settings,
        )
    }

    @BeforeTest
    fun setUp() {
        val repository = ReadingReminderRepositoryImpl(FakePreferencesDataStore(emptyPreferences()))
        scheduler = FakeReadingReminderScheduler(repository)
        observeSettings = ObserveReadingReminderSettingsUseCase(repository)
        setEnabled = SetReadingReminderEnabledUseCase(
            repository = repository,
            scheduler = scheduler,
        )
        setTime = SetReadingReminderTimeUseCase(
            repository = repository,
            scheduler = scheduler,
        )
    }
}
