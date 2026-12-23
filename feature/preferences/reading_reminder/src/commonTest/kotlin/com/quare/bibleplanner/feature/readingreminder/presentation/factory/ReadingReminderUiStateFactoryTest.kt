package com.quare.bibleplanner.feature.readingreminder.presentation.factory

import com.quare.bibleplanner.core.provider.platform.notification.NotificationPermissionStatus
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderSettingsModel
import com.quare.bibleplanner.feature.readingreminder.presentation.model.ReadingReminderContentModel
import com.quare.bibleplanner.feature.readingreminder.presentation.model.ReadingReminderUiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalTime
import software.quare.loadable.Loadable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class ReadingReminderUiStateFactoryTest {
    private val storedTime = LocalTime(
        hour = 6,
        minute = 45,
    )
    private lateinit var factory: ReadingReminderUiStateFactory
    private lateinit var settings: MutableStateFlow<ReadingReminderSettingsModel?>

    @Test
    fun `GIVEN nothing known yet WHEN creating the initial state THEN it loads with the picker closed`() {
        // Given
        prepareScenario(isStoredOn = true)

        // When
        val state = factory.createInitialState()

        // Then
        assertEquals(
            expected = ReadingReminderUiState(
                content = Loadable.Loading,
                isTimePickerVisible = false,
            ),
            actual = state,
        )
    }

    @Test
    fun `GIVEN unknown stored settings WHEN the permission is known THEN no content is shown yet`() = runTest {
        // Given
        prepareScenario(isStoredOn = null)

        // When
        val states = collectStates(permissionStatus = MutableStateFlow(NotificationPermissionStatus.GRANTED))

        // Then
        assertTrue(states.isEmpty())
    }

    @Test
    fun `GIVEN stored settings WHEN the permission is unknown THEN no content is shown yet`() = runTest {
        // Given
        prepareScenario(isStoredOn = true)

        // When
        val states = collectStates(permissionStatus = emptyFlow())

        // Then
        assertTrue(states.isEmpty())
    }

    @Test
    fun `GIVEN a reminder stored on WHEN notifications are allowed THEN the switch is on`() = runTest {
        // Given
        prepareScenario(isStoredOn = true)

        // When
        val states = collectStates(permissionStatus = MutableStateFlow(NotificationPermissionStatus.GRANTED))

        // Then
        assertEquals(
            expected = loadedContent(
                isOn = true,
                isBlockedBySystem = false,
            ),
            actual = states.single().content,
        )
    }

    @Test
    fun `GIVEN a reminder stored off WHEN notifications are allowed THEN the switch is off`() = runTest {
        // Given
        prepareScenario(isStoredOn = false)

        // When
        val states = collectStates(permissionStatus = MutableStateFlow(NotificationPermissionStatus.GRANTED))

        // Then
        assertEquals(
            expected = loadedContent(
                isOn = false,
                isBlockedBySystem = false,
            ),
            actual = states.single().content,
        )
    }

    @Test
    fun `GIVEN a reminder stored on WHEN the permission can be asked for THEN the switch is off and not blocked`() =
        runTest {
            // Given
            prepareScenario(isStoredOn = true)

            // When
            val states = collectStates(permissionStatus = MutableStateFlow(NotificationPermissionStatus.CAN_ASK))

            // Then
            assertEquals(
                expected = loadedContent(
                    isOn = false,
                    isBlockedBySystem = false,
                ),
                actual = states.single().content,
            )
        }

    @Test
    fun `GIVEN a reminder stored on WHEN notifications are blocked THEN the switch is off and blocked`() = runTest {
        // Given
        prepareScenario(isStoredOn = true)

        // When
        val states = collectStates(permissionStatus = MutableStateFlow(NotificationPermissionStatus.BLOCKED))

        // Then
        assertEquals(
            expected = loadedContent(
                isOn = false,
                isBlockedBySystem = true,
            ),
            actual = states.single().content,
        )
    }

    @Test
    fun `GIVEN the sheet open WHEN the stored settings change THEN the state follows them`() = runTest {
        // Given
        prepareScenario(isStoredOn = false)
        val states = collectStates(permissionStatus = MutableStateFlow(NotificationPermissionStatus.GRANTED))
        val newTime = LocalTime(
            hour = 21,
            minute = 5,
        )

        // When
        settings.value = ReadingReminderSettingsModel(
            isEnabled = true,
            time = newTime,
        )
        runCurrent()

        // Then
        assertEquals(
            expected = loadedContent(
                isOn = true,
                isBlockedBySystem = false,
                time = newTime,
            ),
            actual = states.last().content,
        )
    }

    @Test
    fun `GIVEN the sheet open WHEN the time picker opens THEN the state shows it`() = runTest {
        // Given
        prepareScenario(isStoredOn = true)
        val isTimePickerVisible = MutableStateFlow(false)
        val states = collectStates(
            permissionStatus = MutableStateFlow(NotificationPermissionStatus.GRANTED),
            isTimePickerVisible = isTimePickerVisible,
        )

        // When
        isTimePickerVisible.value = true
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(false, true),
            actual = states.map { it.isTimePickerVisible },
        )
    }

    private fun loadedContent(
        isOn: Boolean,
        isBlockedBySystem: Boolean,
        time: LocalTime = storedTime,
    ): Loadable<ReadingReminderContentModel> = Loadable.Loaded(
        ReadingReminderContentModel(
            isOn = isOn,
            time = time,
            isBlockedBySystem = isBlockedBySystem,
        ),
    )

    private fun TestScope.collectStates(
        permissionStatus: Flow<NotificationPermissionStatus>,
        isTimePickerVisible: Flow<Boolean> = MutableStateFlow(false),
    ): List<ReadingReminderUiState> {
        val states = mutableListOf<ReadingReminderUiState>()
        backgroundScope.launch {
            factory
                .create(
                    permissionStatus = permissionStatus,
                    isTimePickerVisible = isTimePickerVisible,
                ).collect(states::add)
        }
        runCurrent()
        return states
    }

    private fun prepareScenario(isStoredOn: Boolean?) {
        settings = MutableStateFlow(
            isStoredOn?.let { isEnabled ->
                ReadingReminderSettingsModel(
                    isEnabled = isEnabled,
                    time = storedTime,
                )
            },
        )
        factory = ReadingReminderUiStateFactory(
            observeReadingReminderSettings = { settings.filterNotNull() },
        )
    }
}
