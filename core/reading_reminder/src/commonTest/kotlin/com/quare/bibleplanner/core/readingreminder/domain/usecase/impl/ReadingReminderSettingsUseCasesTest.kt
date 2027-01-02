package com.quare.bibleplanner.core.readingreminder.domain.usecase.impl

import androidx.datastore.preferences.core.emptyPreferences
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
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
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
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
    private val snoozedUntil = LocalDateTime(
        year = 2026,
        month = 12,
        day = 10,
        hour = 8,
        minute = 10,
    )
    private val location = PlanDayLocationModel(
        weekNumber = 2,
        dayNumber = 3,
        readingPlanType = ReadingPlanType.CHRONOLOGICAL,
    )
    private val trackedEvents = mutableListOf<Pair<String, Map<String, Any>>>()
    private lateinit var repository: ReadingReminderRepositoryImpl
    private lateinit var scheduler: FakeReadingReminderScheduler
    private lateinit var observeSettings: ObserveReadingReminderSettingsUseCase
    private lateinit var setEnabled: SetReadingReminderEnabledUseCase
    private lateinit var setTime: SetReadingReminderTimeUseCase
    private lateinit var snooze: SnoozeReadingReminderUseCase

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

    @Test
    fun `GIVEN a reminder put off WHEN turning it off THEN forgets when it comes back`() = runTest {
        // Given
        setEnabled(true)
        repository.setSnoozedUntil(snoozedUntil)

        // When
        setEnabled(false)

        // Then
        assertNull(repository.getSnoozedUntil())
    }

    @Test
    fun `GIVEN the notification of a day WHEN putting it off THEN the scheduler puts off the reminder of that day`() =
        runTest {
            // When
            snooze(location)

            // Then
            assertEquals(listOf(location), scheduler.snoozedLocations)
        }

    @Test
    fun `GIVEN a reminder put off once WHEN putting it off again THEN tracks each press without parameters`() =
        runTest {
            // Given
            snooze(location)

            // When
            snooze(location)

            // Then
            val expectedEvent = "reading_reminder_snoozed" to emptyMap<String, Any>()
            assertEquals(listOf(expectedEvent, expectedEvent), trackedEvents)
        }

    @BeforeTest
    fun setUp() {
        // Takes a while to write, as the disk of a phone does, so a caller can be cancelled halfway.
        val dataStore = FakePreferencesDataStore(
            initial = emptyPreferences(),
            beforeWrite = { delay(10.milliseconds) },
        )
        repository = ReadingReminderRepositoryImpl(dataStore)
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
        snooze = SnoozeReadingReminderUseCase(
            scheduler = scheduler,
            trackEvent = { name, params -> trackedEvents += name to params },
        )
    }
}
