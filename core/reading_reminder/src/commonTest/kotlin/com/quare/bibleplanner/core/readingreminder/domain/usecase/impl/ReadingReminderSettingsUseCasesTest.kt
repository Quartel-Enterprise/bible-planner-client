package com.quare.bibleplanner.core.readingreminder.domain.usecase.impl

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import com.quare.bibleplanner.core.readingreminder.data.repository.ReadingReminderRepositoryImpl
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderSettingsModel
import com.quare.bibleplanner.core.readingreminder.fake.FakeReadingReminderScheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalTime
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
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

    @Test
    fun `GIVEN a time still being saved WHEN the caller is cancelled THEN saves and schedules it anyway`() = runTest {
        // Given
        val closingSheet = launch { setTime(eveningTime) }
        runCurrent()

        // When
        closingSheet.cancelAndJoin()

        // Then
        val expectedSettings = ReadingReminderSettingsModel(
            isEnabled = false,
            time = eveningTime,
        )
        assertEquals(expectedSettings, observeSettings().first())
        assertEquals(listOf(expectedSettings), scheduler.scheduledSettings)
    }

    @Test
    fun `GIVEN the reminder still being turned on WHEN the caller is cancelled THEN saves and schedules it anyway`() =
        runTest {
            // Given
            val closingSheet = launch { setEnabled(true) }
            runCurrent()

            // When
            closingSheet.cancelAndJoin()

            // Then
            val expectedSettings = ReadingReminderSettingsModel(
                isEnabled = true,
                time = defaultTime,
            )
            assertEquals(expectedSettings, observeSettings().first())
            assertEquals(listOf(expectedSettings), scheduler.scheduledSettings)
        }

    @BeforeTest
    fun setUp() {
        val repository = ReadingReminderRepositoryImpl(SlowPreferencesDataStore())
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

// Takes a while to write, as the disk of a phone does, so a caller can be cancelled halfway.
private class SlowPreferencesDataStore(
    private val dataStore: DataStore<Preferences> = FakePreferencesDataStore(emptyPreferences()),
) : DataStore<Preferences> by dataStore {
    private val writeTime = 10.milliseconds

    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
        delay(writeTime)
        return dataStore.updateData(transform)
    }
}
