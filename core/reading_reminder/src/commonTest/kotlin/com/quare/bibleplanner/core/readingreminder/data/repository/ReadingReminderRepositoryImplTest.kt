package com.quare.bibleplanner.core.readingreminder.data.repository

import androidx.datastore.preferences.core.emptyPreferences
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderSettingsModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
internal class ReadingReminderRepositoryImplTest {
    private val defaultTime = LocalTime(
        hour = 7,
        minute = 0,
    )
    private val eveningTime = LocalTime(
        hour = 21,
        minute = 45,
    )
    private val changedAt = LocalDateTime(
        year = 2026,
        month = 12,
        day = 10,
        hour = 8,
        minute = 5,
    )
    private val snoozedUntil = LocalDateTime(
        year = 2026,
        month = 12,
        day = 10,
        hour = 8,
        minute = 10,
        second = 25,
    )
    private val settledDate = LocalDate(
        year = 2026,
        month = 12,
        day = 11,
    )
    private lateinit var dataStore: FakePreferencesDataStore
    private lateinit var repository: ReadingReminderRepositoryImpl

    @Test
    fun `GIVEN nothing stored WHEN observing the settings THEN the reminder is off at seven in the morning`() =
        runTest {
            // When
            val settings = repository.observeSettings().first()

            // Then
            assertEquals(
                ReadingReminderSettingsModel(
                    isEnabled = false,
                    time = defaultTime,
                ),
                settings,
            )
        }

    @Test
    fun `GIVEN no time chosen WHEN turning the reminder on THEN keeps the default time`() = runTest {
        // When
        repository.setEnabled(true)

        // Then
        assertEquals(
            ReadingReminderSettingsModel(
                isEnabled = true,
                time = defaultTime,
            ),
            repository.observeSettings().first(),
        )
    }

    @Test
    fun `GIVEN the reminder off WHEN choosing a time THEN keeps it off at that time`() = runTest {
        // When
        repository.setTime(eveningTime)

        // Then
        assertEquals(
            ReadingReminderSettingsModel(
                isEnabled = false,
                time = eveningTime,
            ),
            repository.observeSettings().first(),
        )
    }

    @Test
    fun `GIVEN a chosen time WHEN turning the reminder off THEN remembers the time`() = runTest {
        // Given
        repository.setEnabled(true)
        repository.setTime(eveningTime)

        // When
        repository.setEnabled(false)

        // Then
        assertEquals(
            ReadingReminderSettingsModel(
                isEnabled = false,
                time = eveningTime,
            ),
            repository.observeSettings().first(),
        )
    }

    @Test
    fun `GIVEN settings chosen before WHEN the app starts again THEN they are still there`() = runTest {
        // Given
        repository.setEnabled(true)
        repository.setTime(eveningTime)

        // When
        val settings = ReadingReminderRepositoryImpl(dataStore).observeSettings().first()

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
    fun `GIVEN someone observing the settings WHEN they change THEN emits each change`() = runTest {
        // Given
        val emissions = mutableListOf<ReadingReminderSettingsModel>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            repository.observeSettings().collect(emissions::add)
        }

        // When
        repository.setEnabled(true)
        repository.setTime(eveningTime)

        // Then
        assertEquals(
            listOf(
                ReadingReminderSettingsModel(
                    isEnabled = false,
                    time = defaultTime,
                ),
                ReadingReminderSettingsModel(
                    isEnabled = true,
                    time = defaultTime,
                ),
                ReadingReminderSettingsModel(
                    isEnabled = true,
                    time = eveningTime,
                ),
            ),
            emissions,
        )
    }

    @Test
    fun `GIVEN nothing stored WHEN reading the settled date THEN there is none`() = runTest {
        // When
        val date = repository.getSettledDate()

        // Then
        assertNull(date)
    }

    @Test
    fun `GIVEN a settled date kept WHEN reading it THEN returns the same date`() = runTest {
        // Given
        repository.setSettledDate(settledDate)

        // When
        val date = repository.getSettledDate()

        // Then
        assertEquals(settledDate, date)
    }

    @Test
    fun `GIVEN nothing stored WHEN reading when the settings changed THEN there is no moment`() = runTest {
        // When
        val changedAt = repository.getChangedAt()

        // Then
        assertNull(changedAt)
    }

    @Test
    fun `GIVEN the moment of a change kept WHEN reading it THEN returns the same moment`() = runTest {
        // Given
        repository.setChangedAt(changedAt)

        // When
        val keptMoment = repository.getChangedAt()

        // Then
        assertEquals(changedAt, keptMoment)
    }

    @Test
    fun `GIVEN nothing put off WHEN reading when it comes back THEN there is no moment`() = runTest {
        // When
        val keptMoment = repository.getSnoozedUntil()

        // Then
        assertNull(keptMoment)
    }

    @Test
    fun `GIVEN a reminder put off WHEN the app starts again THEN it still knows when it comes back`() = runTest {
        // Given
        repository.setSnoozedUntil(snoozedUntil)

        // When
        val keptMoment = ReadingReminderRepositoryImpl(dataStore).getSnoozedUntil()

        // Then
        assertEquals(snoozedUntil, keptMoment)
    }

    @Test
    fun `GIVEN a reminder put off WHEN forgetting it THEN there is no moment`() = runTest {
        // Given
        repository.setSnoozedUntil(snoozedUntil)

        // When
        repository.setSnoozedUntil(null)

        // Then
        assertNull(repository.getSnoozedUntil())
    }

    @BeforeTest
    fun setUp() {
        dataStore = FakePreferencesDataStore(emptyPreferences())
        repository = ReadingReminderRepositoryImpl(dataStore)
    }
}
