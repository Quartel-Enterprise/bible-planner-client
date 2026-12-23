package com.quare.bibleplanner.feature.readingreminder.presentation.viewmodel

import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.provider.platform.notification.NotificationPermissionPromptResult
import com.quare.bibleplanner.core.provider.platform.notification.NotificationPermissionStatus
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderSettingsModel
import com.quare.bibleplanner.feature.readingreminder.presentation.factory.ReadingReminderUiStateFactory
import com.quare.bibleplanner.feature.readingreminder.presentation.model.ReadingReminderContentModel
import com.quare.bibleplanner.feature.readingreminder.presentation.model.ReadingReminderUiAction
import com.quare.bibleplanner.feature.readingreminder.presentation.model.ReadingReminderUiEvent
import com.quare.bibleplanner.feature.readingreminder.presentation.model.ReadingReminderUiState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalTime
import software.quare.loadable.Loadable
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class ReadingReminderViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val storedTime = LocalTime(
        hour = 6,
        minute = 45,
    )
    private lateinit var viewModel: ReadingReminderViewModel
    private lateinit var reminder: InMemoryReminder
    private lateinit var notifications: FakeSystemNotifications
    private lateinit var actions: List<ReadingReminderUiAction>
    private lateinit var commands: List<NavigationCommand>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN the permission still being read WHEN observing the state THEN it is loading`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(statusGate = CompletableDeferred())

            // When
            runCurrent()

            // Then
            assertEquals(
                expected = ReadingReminderUiState(
                    content = Loadable.Loading,
                    isTimePickerVisible = false,
                ),
                actual = viewModel.uiState.value,
            )
        }

    @Test
    fun `GIVEN a reminder stored on and allowed WHEN opening the sheet THEN shows it on at the stored time`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isStoredOn = true)

            // When
            runCurrent()

            // Then
            assertEquals(
                expected = ReadingReminderUiState(
                    content = loadedContent(isOn = true),
                    isTimePickerVisible = false,
                ),
                actual = viewModel.uiState.value,
            )
        }

    @Test
    fun `GIVEN notifications allowed WHEN turning the reminder on THEN stores it on without a prompt`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(ReadingReminderUiEvent.OnToggleClick(isNewValueOn = true))
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(true),
                actual = reminder.enabledWrites,
            )
            assertEquals(
                expected = 0,
                actual = notifications.promptCount,
            )
            assertEquals(
                expected = loadedContent(isOn = true),
                actual = viewModel.uiState.value.content,
            )
            assertEquals(
                expected = listOf(toggled(isEnabled = true)),
                actual = trackedEvents,
            )
        }

    @Test
    fun `GIVEN the permission can be asked for WHEN the prompt is open THEN nothing is stored or tracked yet`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = NotificationPermissionStatus.CAN_ASK,
                promptGate = CompletableDeferred(),
            )

            // When
            viewModel.onEvent(ReadingReminderUiEvent.OnToggleClick(isNewValueOn = true))
            runCurrent()

            // Then
            assertEquals(
                expected = 1,
                actual = notifications.promptCount,
            )
            assertTrue(reminder.enabledWrites.isEmpty())
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN the prompt still opening WHEN the switch is tapped again THEN asks only once`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = NotificationPermissionStatus.CAN_ASK,
                promptGate = CompletableDeferred(),
            )

            // When
            viewModel.onEvent(ReadingReminderUiEvent.OnToggleClick(isNewValueOn = true))
            viewModel.onEvent(ReadingReminderUiEvent.OnToggleClick(isNewValueOn = true))
            runCurrent()

            // Then
            assertEquals(
                expected = 1,
                actual = notifications.promptCount,
            )
        }

    @Test
    fun `GIVEN the permission can be asked for WHEN the person allows it THEN stores the reminder on`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = NotificationPermissionStatus.CAN_ASK,
                statusAfterPrompt = NotificationPermissionStatus.GRANTED,
            )

            // When
            viewModel.onEvent(ReadingReminderUiEvent.OnToggleClick(isNewValueOn = true))
            runCurrent()

            // Then
            assertEquals(
                expected = 1,
                actual = notifications.promptCount,
            )
            assertEquals(
                expected = listOf(true),
                actual = reminder.enabledWrites,
            )
            assertEquals(
                expected = loadedContent(isOn = true),
                actual = viewModel.uiState.value.content,
            )
            assertEquals(
                expected = listOf(toggled(isEnabled = true)),
                actual = trackedEvents,
            )
        }

    @Test
    fun `GIVEN a reminder stored off WHEN the person refuses the prompt THEN it stays off and can be asked again`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = NotificationPermissionStatus.CAN_ASK,
                statusAfterPrompt = NotificationPermissionStatus.CAN_ASK,
            )

            // When
            viewModel.onEvent(ReadingReminderUiEvent.OnToggleClick(isNewValueOn = true))
            runCurrent()

            // Then
            assertTrue(reminder.enabledWrites.isEmpty())
            assertEquals(
                expected = loadedContent(isOn = false),
                actual = viewModel.uiState.value.content,
            )
            assertEquals(
                expected = listOf(toggled(isEnabled = false)),
                actual = trackedEvents,
            )
        }

    @Test
    fun `GIVEN a reminder stored on WHEN the person refuses the prompt THEN what was stored is kept`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                isStoredOn = true,
                status = NotificationPermissionStatus.CAN_ASK,
                statusAfterPrompt = NotificationPermissionStatus.CAN_ASK,
            )

            // When
            viewModel.onEvent(ReadingReminderUiEvent.OnToggleClick(isNewValueOn = true))
            runCurrent()

            // Then
            assertTrue(reminder.settings.value.isEnabled)
            assertEquals(
                expected = loadedContent(isOn = false),
                actual = viewModel.uiState.value.content,
            )
            assertEquals(
                expected = listOf(toggled(isEnabled = false)),
                actual = trackedEvents,
            )
        }

    @Test
    fun `GIVEN the permission can be asked for WHEN the person refuses for good THEN the sheet turns to blocked`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = NotificationPermissionStatus.CAN_ASK,
                statusAfterPrompt = NotificationPermissionStatus.BLOCKED,
            )

            // When
            viewModel.onEvent(ReadingReminderUiEvent.OnToggleClick(isNewValueOn = true))
            runCurrent()

            // Then
            assertTrue(reminder.enabledWrites.isEmpty())
            assertEquals(
                expected = loadedContent(
                    isOn = false,
                    isBlockedBySystem = true,
                ),
                actual = viewModel.uiState.value.content,
            )
        }

    @Test
    fun `GIVEN notifications blocked WHEN turning the reminder on THEN stores nothing and shows no prompt`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = NotificationPermissionStatus.BLOCKED)

            // When
            viewModel.onEvent(ReadingReminderUiEvent.OnToggleClick(isNewValueOn = true))
            runCurrent()

            // Then
            assertTrue(reminder.enabledWrites.isEmpty())
            assertEquals(
                expected = 0,
                actual = notifications.promptCount,
            )
            assertEquals(
                expected = listOf(toggled(isEnabled = false)),
                actual = trackedEvents,
            )
        }

    @Test
    fun `GIVEN a reminder on WHEN turning it off THEN stores it off`() = runTest(testDispatcher) {
        // Given
        prepareScenario(isStoredOn = true)

        // When
        viewModel.onEvent(ReadingReminderUiEvent.OnToggleClick(isNewValueOn = false))
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(false),
            actual = reminder.enabledWrites,
        )
        assertEquals(
            expected = loadedContent(isOn = false),
            actual = viewModel.uiState.value.content,
        )
        assertEquals(
            expected = listOf(toggled(isEnabled = false)),
            actual = trackedEvents,
        )
    }

    @Test
    fun `GIVEN the permission can be asked for WHEN turning the reminder off THEN stores it off without a prompt`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                isStoredOn = true,
                status = NotificationPermissionStatus.CAN_ASK,
            )

            // When
            viewModel.onEvent(ReadingReminderUiEvent.OnToggleClick(isNewValueOn = false))
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(false),
                actual = reminder.enabledWrites,
            )
            assertEquals(
                expected = 0,
                actual = notifications.promptCount,
            )
        }

    @Test
    fun `GIVEN the sheet WHEN tapping the time THEN opens the picker and tracks the click`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(ReadingReminderUiEvent.OnTimeClick)
        runCurrent()

        // Then
        assertTrue(viewModel.uiState.value.isTimePickerVisible)
        assertEquals(
            expected = listOf("reading_reminder_time_clicked" to emptyMap<String, Any>()),
            actual = trackedEvents,
        )
    }

    @Test
    fun `GIVEN the picker open WHEN choosing a time THEN stores that exact time and closes the picker`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(ReadingReminderUiEvent.OnTimeClick)
            runCurrent()

            // When
            viewModel.onEvent(
                ReadingReminderUiEvent.OnTimeSelected(
                    hour = 21,
                    minute = 35,
                ),
            )
            runCurrent()

            // Then
            val chosenTime = LocalTime(
                hour = 21,
                minute = 35,
            )
            assertEquals(
                expected = listOf(chosenTime),
                actual = reminder.timeWrites,
            )
            assertEquals(
                expected = ReadingReminderUiState(
                    content = loadedContent(
                        isOn = false,
                        time = chosenTime,
                    ),
                    isTimePickerVisible = false,
                ),
                actual = viewModel.uiState.value,
            )
        }

    @Test
    fun `GIVEN a reminder off WHEN choosing a time THEN the reminder stays off`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(
            ReadingReminderUiEvent.OnTimeSelected(
                hour = 0,
                minute = 0,
            ),
        )
        runCurrent()

        // Then
        assertTrue(reminder.enabledWrites.isEmpty())
        assertEquals(
            expected = listOf(
                LocalTime(
                    hour = 0,
                    minute = 0,
                ),
            ),
            actual = reminder.timeWrites,
        )
    }

    @Test
    fun `GIVEN the picker open WHEN dismissing it THEN closes it and changes nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(isStoredOn = true)
        viewModel.onEvent(ReadingReminderUiEvent.OnTimeClick)
        runCurrent()

        // When
        viewModel.onEvent(ReadingReminderUiEvent.OnTimePickerDismiss)
        runCurrent()

        // Then
        assertTrue(reminder.timeWrites.isEmpty())
        assertTrue(reminder.enabledWrites.isEmpty())
        assertEquals(
            expected = ReadingReminderUiState(
                content = loadedContent(isOn = true),
                isTimePickerVisible = false,
            ),
            actual = viewModel.uiState.value,
        )
    }

    @Test
    fun `GIVEN notifications blocked WHEN tapping open settings THEN asks to open the notification settings`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = NotificationPermissionStatus.BLOCKED)

            // When
            viewModel.onEvent(ReadingReminderUiEvent.OnOpenSettingsClick)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<ReadingReminderUiAction>(ReadingReminderUiAction.OpenNotificationSettings),
                actual = actions,
            )
            assertTrue(reminder.enabledWrites.isEmpty())
        }

    @Test
    fun `GIVEN a trip to the settings WHEN coming back allowed THEN turns the reminder on and tracks it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = NotificationPermissionStatus.BLOCKED)
            openSettingsAndSet(NotificationPermissionStatus.GRANTED)
            trackedEvents.clear()

            // When
            viewModel.onEvent(ReadingReminderUiEvent.OnResume)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(true),
                actual = reminder.enabledWrites,
            )
            assertEquals(
                expected = loadedContent(isOn = true),
                actual = viewModel.uiState.value.content,
            )
            assertEquals(
                expected = listOf(toggled(isEnabled = true)),
                actual = trackedEvents,
            )
        }

    @Test
    fun `GIVEN a trip to the settings WHEN coming back still blocked THEN nothing changes`() = runTest(testDispatcher) {
        // Given
        prepareScenario(status = NotificationPermissionStatus.BLOCKED)
        openSettingsAndSet(NotificationPermissionStatus.BLOCKED)
        trackedEvents.clear()

        // When
        viewModel.onEvent(ReadingReminderUiEvent.OnResume)
        runCurrent()

        // Then
        assertTrue(reminder.enabledWrites.isEmpty())
        assertEquals(
            expected = loadedContent(
                isOn = false,
                isBlockedBySystem = true,
            ),
            actual = viewModel.uiState.value.content,
        )
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a reminder left off WHEN resuming newly allowed without a trip THEN only the permission is refreshed`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = NotificationPermissionStatus.BLOCKED)
            notifications.status = NotificationPermissionStatus.GRANTED

            // When
            viewModel.onEvent(ReadingReminderUiEvent.OnResume)
            runCurrent()

            // Then
            assertTrue(reminder.enabledWrites.isEmpty())
            assertEquals(
                expected = loadedContent(isOn = false),
                actual = viewModel.uiState.value.content,
            )
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN a reminder on WHEN resuming with notifications turned off THEN shows it blocked and keeps it stored`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isStoredOn = true)
            notifications.status = NotificationPermissionStatus.BLOCKED

            // When
            viewModel.onEvent(ReadingReminderUiEvent.OnResume)
            runCurrent()

            // Then
            assertTrue(reminder.settings.value.isEnabled)
            assertEquals(
                expected = loadedContent(
                    isOn = false,
                    isBlockedBySystem = true,
                ),
                actual = viewModel.uiState.value.content,
            )
        }

    @Test
    fun `GIVEN a reminder turned off after a trip WHEN resuming again THEN it stays off`() = runTest(testDispatcher) {
        // Given
        prepareScenario(status = NotificationPermissionStatus.BLOCKED)
        openSettingsAndSet(NotificationPermissionStatus.GRANTED)
        viewModel.onEvent(ReadingReminderUiEvent.OnResume)
        viewModel.onEvent(ReadingReminderUiEvent.OnToggleClick(isNewValueOn = false))
        runCurrent()

        // When
        viewModel.onEvent(ReadingReminderUiEvent.OnResume)
        runCurrent()

        // Then
        assertFalse(reminder.settings.value.isEnabled)
    }

    @Test
    fun `GIVEN a trip that ended blocked WHEN resuming later allowed THEN the reminder stays off`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = NotificationPermissionStatus.BLOCKED)
            openSettingsAndSet(NotificationPermissionStatus.BLOCKED)
            viewModel.onEvent(ReadingReminderUiEvent.OnResume)
            runCurrent()
            notifications.status = NotificationPermissionStatus.GRANTED

            // When
            viewModel.onEvent(ReadingReminderUiEvent.OnResume)
            runCurrent()

            // Then
            assertTrue(reminder.enabledWrites.isEmpty())
        }

    @Test
    fun `GIVEN a first trip that ended blocked WHEN a second one comes back allowed THEN turns the reminder on`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = NotificationPermissionStatus.BLOCKED)
            openSettingsAndSet(NotificationPermissionStatus.BLOCKED)
            viewModel.onEvent(ReadingReminderUiEvent.OnResume)
            runCurrent()
            openSettingsAndSet(NotificationPermissionStatus.GRANTED)

            // When
            viewModel.onEvent(ReadingReminderUiEvent.OnResume)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(true),
                actual = reminder.enabledWrites,
            )
        }

    @Test
    fun `GIVEN the sheet WHEN dismissing THEN navigates back`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(ReadingReminderUiEvent.OnDismiss)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf<NavigationCommand>(NavigationCommand.NavigateBack),
            actual = commands,
        )
    }

    @Test
    fun `GIVEN a stored reminder WHEN watching the state THEN delivers it as loaded`() = runTest(testDispatcher) {
        // Given
        prepareScenario(isStoredOn = true)
        val watchedStates = mutableListOf<ReadingReminderUiState>()

        // When
        viewModel.stateWatcher.observe { watchedStates += it }
        runCurrent()

        // Then
        assertEquals(
            expected = loadedContent(isOn = true),
            actual = watchedStates.last().content,
        )
    }

    @Test
    fun `GIVEN the actions are watched WHEN tapping open settings THEN delivers the action`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = NotificationPermissionStatus.BLOCKED)
            val watchedActions = mutableListOf<ReadingReminderUiAction>()
            viewModel.actionWatcher.observe { watchedActions += it }

            // When
            viewModel.onEvent(ReadingReminderUiEvent.OnOpenSettingsClick)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<ReadingReminderUiAction>(ReadingReminderUiAction.OpenNotificationSettings),
                actual = watchedActions,
            )
        }

    @Test
    fun `GIVEN a prompt the system no longer shows WHEN turning it on THEN offers the settings`() = runTest {
        // Given
        prepareScenario(
            status = NotificationPermissionStatus.CAN_ASK,
            statusAfterPrompt = NotificationPermissionStatus.CAN_ASK,
            promptResult = NotificationPermissionPromptResult.PERMANENTLY_DENIED,
        )

        // When
        viewModel.onEvent(ReadingReminderUiEvent.OnToggleClick(isNewValueOn = true))
        runCurrent()
        viewModel.onEvent(ReadingReminderUiEvent.OnResume)
        runCurrent()

        // Then
        assertEquals(
            loadedContent(
                isOn = false,
                isBlockedBySystem = true,
            ),
            viewModel.uiState.value.content,
        )
    }

    private fun loadedContent(
        isOn: Boolean,
        isBlockedBySystem: Boolean = false,
        time: LocalTime = storedTime,
    ): Loadable<ReadingReminderContentModel> = Loadable.Loaded(
        ReadingReminderContentModel(
            isOn = isOn,
            time = time,
            isBlockedBySystem = isBlockedBySystem,
        ),
    )

    private fun toggled(isEnabled: Boolean): Pair<String, Map<String, Any>> =
        "reading_reminder_toggled" to mapOf("is_enabled" to isEnabled)

    private fun TestScope.openSettingsAndSet(status: NotificationPermissionStatus) {
        viewModel.onEvent(ReadingReminderUiEvent.OnOpenSettingsClick)
        runCurrent()
        notifications.status = status
    }

    private fun TestScope.prepareScenario(
        isStoredOn: Boolean = false,
        status: NotificationPermissionStatus = NotificationPermissionStatus.GRANTED,
        statusAfterPrompt: NotificationPermissionStatus = NotificationPermissionStatus.GRANTED,
        promptResult: NotificationPermissionPromptResult = statusAfterPrompt.toPromptResult(),
        statusGate: CompletableDeferred<Unit> = CompletableDeferred(Unit),
        promptGate: CompletableDeferred<Unit> = CompletableDeferred(Unit),
    ) {
        val navigator = Navigator()
        trackedEvents = mutableListOf()
        reminder = InMemoryReminder(
            ReadingReminderSettingsModel(
                isEnabled = isStoredOn,
                time = storedTime,
            ),
        )
        notifications = FakeSystemNotifications(
            status = status,
            statusAfterPrompt = statusAfterPrompt,
            promptResult = promptResult,
            statusGate = statusGate,
            promptGate = promptGate,
        )
        viewModel = ReadingReminderViewModel(
            setReadingReminderEnabled = reminder::setEnabled,
            setReadingReminderTime = reminder::setTime,
            getNotificationPermissionStatus = notifications::readStatus,
            requestNotificationPermission = notifications::prompt,
            navigator = navigator,
            uiStateFactory = ReadingReminderUiStateFactory(
                observeReadingReminderSettings = { reminder.settings },
            ),
            trackEvent = { name, params -> trackedEvents += name to params },
        )
        actions = mutableListOf<ReadingReminderUiAction>().also { collected ->
            backgroundScope.launch { viewModel.uiAction.collect { collected += it } }
        }
        commands = mutableListOf<NavigationCommand>().also { collected ->
            backgroundScope.launch { navigator.commands.collect { collected += it } }
        }
        backgroundScope.launch { viewModel.uiState.collect { } }
        runCurrent()
    }
}

private class InMemoryReminder(
    initialSettings: ReadingReminderSettingsModel,
) {
    val settings = MutableStateFlow(initialSettings)
    val enabledWrites = mutableListOf<Boolean>()
    val timeWrites = mutableListOf<LocalTime>()

    suspend fun setEnabled(isEnabled: Boolean) {
        enabledWrites += isEnabled
        settings.emit(settings.value.copy(isEnabled = isEnabled))
    }

    suspend fun setTime(time: LocalTime) {
        timeWrites += time
        settings.emit(settings.value.copy(time = time))
    }
}

private class FakeSystemNotifications(
    var status: NotificationPermissionStatus,
    private val statusAfterPrompt: NotificationPermissionStatus,
    private val promptResult: NotificationPermissionPromptResult,
    private val statusGate: CompletableDeferred<Unit>,
    private val promptGate: CompletableDeferred<Unit>,
) {
    var promptCount: Int = 0
        private set

    suspend fun readStatus(): NotificationPermissionStatus {
        statusGate.await()
        return status
    }

    suspend fun prompt(): NotificationPermissionPromptResult {
        promptCount++
        promptGate.await()
        status = statusAfterPrompt
        return promptResult
    }
}

private fun NotificationPermissionStatus.toPromptResult(): NotificationPermissionPromptResult = when (this) {
    NotificationPermissionStatus.GRANTED -> NotificationPermissionPromptResult.GRANTED
    NotificationPermissionStatus.CAN_ASK -> NotificationPermissionPromptResult.DENIED
    NotificationPermissionStatus.BLOCKED -> NotificationPermissionPromptResult.PERMANENTLY_DENIED
}
