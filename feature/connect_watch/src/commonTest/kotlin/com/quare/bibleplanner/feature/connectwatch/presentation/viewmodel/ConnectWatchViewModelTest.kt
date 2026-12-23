package com.quare.bibleplanner.feature.connectwatch.presentation.viewmodel

import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.ConnectWatchNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkApprovalFailure
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkApprovalResult
import com.quare.bibleplanner.core.watchlink.domain.usecase.ApproveWatchLink
import com.quare.bibleplanner.feature.connectwatch.presentation.model.ConnectWatchStatus
import com.quare.bibleplanner.feature.connectwatch.presentation.model.ConnectWatchUiAction
import com.quare.bibleplanner.feature.connectwatch.presentation.model.ConnectWatchUiEvent
import com.quare.bibleplanner.feature.connectwatch.presentation.model.ConnectWatchUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import software.quare.connectivity.NetworkConnectivityObserver
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class ConnectWatchViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val sentCodes = mutableListOf<String>()
    private val answers = Channel<WatchLinkApprovalResult>(Channel.UNLIMITED)
    private val tracked = mutableListOf<Pair<String, Map<String, Any>>>()
    private val commands = mutableListOf<NavigationCommand>()
    private val actions = mutableListOf<ConnectWatchUiAction>()
    private val submittedEvent: Pair<String, Map<String, Any>> =
        AnalyticsEventNames.WATCH_CONNECT_SUBMITTED to emptyMap()
    private lateinit var isOnline: MutableStateFlow<Boolean>
    private lateinit var viewModel: ConnectWatchViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN an empty field WHEN pasting the code in lowercase with its space THEN shows it as six capitals`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            type("k7m 2qd")

            // Then
            assertState(
                code = CODE,
                status = ConnectWatchStatus.TYPING,
            )
        }

    @Test
    fun `GIVEN an empty field WHEN typing symbols and accented letters THEN drops them`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        type("K-7.Mé\n2/Q_Д٣!D")

        // Then
        assertState(
            code = CODE,
            status = ConnectWatchStatus.TYPING,
        )
    }

    @Test
    fun `GIVEN an empty field WHEN typing a letter whose uppercase is two letters THEN drops it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            type("K7Mß2QD")

            // Then
            assertState(
                code = CODE,
                status = ConnectWatchStatus.TYPING,
            )
        }

    @Test
    fun `GIVEN an empty field WHEN typing more than six characters THEN keeps the first six`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            type("K7M 2QD 9X")

            // Then
            assertState(
                code = CODE,
                status = ConnectWatchStatus.TYPING,
            )
        }

    @Test
    fun `GIVEN a full code WHEN tapping Connect THEN sends it and shows it is being sent`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        type(CODE)

        // When
        viewModel.onEvent(ConnectWatchUiEvent.OnConnectClick)

        // Then
        assertEquals(
            expected = listOf(CODE),
            actual = sentCodes,
        )
        assertState(
            code = CODE,
            status = ConnectWatchStatus.SENDING,
        )
    }

    @Test
    fun `GIVEN a full code WHEN tapping Connect THEN tracks the submission without the code`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            type(CODE)

            // When
            viewModel.onEvent(ConnectWatchUiEvent.OnConnectClick)

            // Then
            assertTracked(submittedEvent)
        }

    @Test
    fun `GIVEN a code being sent WHEN tapping Connect again THEN sends and tracks nothing more`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendCode()

            // When
            viewModel.onEvent(ConnectWatchUiEvent.OnConnectClick)

            // Then
            assertEquals(
                expected = listOf(CODE),
                actual = sentCodes,
            )
            assertTracked(submittedEvent)
        }

    @Test
    fun `GIVEN a code being sent WHEN typing THEN changes nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendCode()

        // When
        type(OTHER_CODE)

        // Then
        assertState(
            code = CODE,
            status = ConnectWatchStatus.SENDING,
        )
    }

    @Test
    fun `GIVEN five characters WHEN tapping Connect THEN sends and tracks nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        type("K7M2Q")

        // When
        viewModel.onEvent(ConnectWatchUiEvent.OnConnectClick)

        // Then
        assertNothingSent()
        assertState(
            code = "K7M2Q",
            status = ConnectWatchStatus.TYPING,
        )
    }

    @Test
    fun `GIVEN a full code and no connection WHEN tapping Connect THEN sends and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isInitiallyOnline = false)
            type(CODE)

            // When
            viewModel.onEvent(ConnectWatchUiEvent.OnConnectClick)

            // Then
            assertNothingSent()
            assertState(
                code = CODE,
                status = ConnectWatchStatus.OFFLINE,
            )
        }

    @Test
    fun `GIVEN a code being sent WHEN it is approved THEN shows the watch as connected`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendCode()

        // When
        approve()

        // Then
        assertState(
            code = CODE,
            status = ConnectWatchStatus.CONNECTED,
        )
    }

    @Test
    fun `GIVEN a code being sent WHEN it is approved THEN says which watch was connected`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendCode()

        // When
        approve()

        // Then
        assertEquals(
            expected = listOf<ConnectWatchUiAction>(ConnectWatchUiAction.NotifyConnected(DEVICE_NAME)),
            actual = actions,
        )
    }

    @Test
    fun `GIVEN a code being sent WHEN it is approved THEN closes the sheet`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendCode()

        // When
        approve()

        // Then
        assertEquals(
            expected = listOf<NavigationCommand>(NavigationCommand.Close(ConnectWatchNavRoute)),
            actual = commands,
        )
    }

    @Test
    fun `GIVEN a code being sent WHEN it is approved THEN tracks the connection and no dismissal`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendCode()

            // When
            approve()

            // Then
            assertTracked(
                submittedEvent,
                AnalyticsEventNames.WATCH_CONNECTED to emptyMap(),
            )
        }

    @Test
    fun `GIVEN a connected watch WHEN tapping Connect again THEN sends nothing more`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendCode()
        approve()

        // When
        viewModel.onEvent(ConnectWatchUiEvent.OnConnectClick)

        // Then
        assertEquals(
            expected = listOf(CODE),
            actual = sentCodes,
        )
    }

    @Test
    fun `GIVEN a connected watch WHEN the connection is lost THEN still shows it as connected`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendCode()
            approve()

            // When
            isOnline.value = false

            // Then
            assertState(
                code = CODE,
                status = ConnectWatchStatus.CONNECTED,
            )
        }

    @Test
    fun `GIVEN a code being sent WHEN it is wrong or expired THEN says so and keeps the code`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendCode()

            // When
            refuse(WatchLinkApprovalFailure.INVALID_CODE)

            // Then
            assertState(
                code = CODE,
                status = ConnectWatchStatus.INVALID_CODE,
            )
        }

    @Test
    fun `GIVEN a code being sent WHEN there were too many attempts THEN says so and keeps the code`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendCode()

            // When
            refuse(WatchLinkApprovalFailure.TOO_MANY_ATTEMPTS)

            // Then
            assertState(
                code = CODE,
                status = ConnectWatchStatus.TOO_MANY_ATTEMPTS,
            )
        }

    @Test
    fun `GIVEN a code being sent WHEN the account has no email THEN says so and keeps the code`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendCode()

            // When
            refuse(WatchLinkApprovalFailure.ACCOUNT_WITHOUT_EMAIL)

            // Then
            assertState(
                code = CODE,
                status = ConnectWatchStatus.ACCOUNT_WITHOUT_EMAIL,
            )
        }

    @Test
    fun `GIVEN a code being sent WHEN the server is unavailable THEN shows the general failure and keeps the code`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendCode()

            // When
            refuse(WatchLinkApprovalFailure.UNAVAILABLE)

            // Then
            assertState(
                code = CODE,
                status = ConnectWatchStatus.FAILED,
            )
        }

    @Test
    fun `GIVEN a device that believes it is online WHEN the refusal is no connection THEN shows the general failure`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendCode()

            // When
            refuse(WatchLinkApprovalFailure.NO_CONNECTION)

            // Then
            assertState(
                code = CODE,
                status = ConnectWatchStatus.FAILED,
            )
        }

    @Test
    fun `GIVEN a code being sent WHEN it is refused THEN the sheet stays and no watch is announced`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendCode()

            // When
            refuse(WatchLinkApprovalFailure.INVALID_CODE)

            // Then
            assertEquals(
                expected = emptyList(),
                actual = commands,
            )
            assertEquals(
                expected = emptyList(),
                actual = actions,
            )
        }

    @Test
    fun `GIVEN a full code WHEN each attempt is refused for another reason THEN tracks each reason in lowercase`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            type(CODE)

            // When
            WatchLinkApprovalFailure.entries.forEach { failure ->
                viewModel.onEvent(ConnectWatchUiEvent.OnConnectClick)
                refuse(failure)
            }

            // Then
            assertTracked(
                submittedEvent,
                failedEvent("invalid_code"),
                submittedEvent,
                failedEvent("too_many_attempts"),
                submittedEvent,
                failedEvent("account_without_email"),
                submittedEvent,
                failedEvent("no_connection"),
                submittedEvent,
                failedEvent("unavailable"),
            )
        }

    @Test
    fun `GIVEN a refused code WHEN tapping Connect again THEN sends the same code again`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendCode()
        refuse(WatchLinkApprovalFailure.UNAVAILABLE)

        // When
        viewModel.onEvent(ConnectWatchUiEvent.OnConnectClick)

        // Then
        assertEquals(
            expected = listOf(CODE, CODE),
            actual = sentCodes,
        )
        assertState(
            code = CODE,
            status = ConnectWatchStatus.SENDING,
        )
    }

    @Test
    fun `GIVEN a refused code WHEN deleting a character THEN clears the error`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendCode()
        refuse(WatchLinkApprovalFailure.INVALID_CODE)

        // When
        type("K7M2Q")

        // Then
        assertState(
            code = "K7M2Q",
            status = ConnectWatchStatus.TYPING,
        )
    }

    @Test
    fun `GIVEN a refused code WHEN typing a character that is dropped THEN the error stays`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendCode()
            refuse(WatchLinkApprovalFailure.INVALID_CODE)

            // When
            type("$CODE ")

            // Then
            assertState(
                code = CODE,
                status = ConnectWatchStatus.INVALID_CODE,
            )
        }

    @Test
    fun `GIVEN a typed code WHEN the connection is lost THEN shows offline and keeps the code`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            type(CODE)

            // When
            isOnline.value = false

            // Then
            assertState(
                code = CODE,
                status = ConnectWatchStatus.OFFLINE,
            )
        }

    @Test
    fun `GIVEN no connection WHEN typing the code THEN takes it and still shows offline`() = runTest(testDispatcher) {
        // Given
        prepareScenario(isInitiallyOnline = false)

        // When
        type(CODE)

        // Then
        assertState(
            code = CODE,
            status = ConnectWatchStatus.OFFLINE,
        )
    }

    @Test
    fun `GIVEN a code typed offline WHEN the connection returns THEN goes back to typing with the code`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isInitiallyOnline = false)
            type(CODE)

            // When
            isOnline.value = true

            // Then
            assertState(
                code = CODE,
                status = ConnectWatchStatus.TYPING,
            )
        }

    @Test
    fun `GIVEN a refused code WHEN the connection is lost THEN shows offline instead of the error`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendCode()
            refuse(WatchLinkApprovalFailure.INVALID_CODE)

            // When
            isOnline.value = false

            // Then
            assertState(
                code = CODE,
                status = ConnectWatchStatus.OFFLINE,
            )
        }

    @Test
    fun `GIVEN a code being sent WHEN the connection is lost THEN keeps sending`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendCode()

        // When
        isOnline.value = false

        // Then
        assertState(
            code = CODE,
            status = ConnectWatchStatus.SENDING,
        )
    }

    @Test
    fun `GIVEN the connection was lost while sending WHEN the code is approved THEN shows the watch as connected`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendCode()
            isOnline.value = false

            // When
            approve()

            // Then
            assertState(
                code = CODE,
                status = ConnectWatchStatus.CONNECTED,
            )
        }

    @Test
    fun `GIVEN the connection was lost while sending WHEN the code is refused THEN shows offline`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendCode()
            isOnline.value = false

            // When
            refuse(WatchLinkApprovalFailure.NO_CONNECTION)

            // Then
            assertState(
                code = CODE,
                status = ConnectWatchStatus.OFFLINE,
            )
        }

    @Test
    fun `GIVEN a refusal that arrived offline WHEN the connection returns THEN goes back to typing with the code`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendCode()
            isOnline.value = false
            refuse(WatchLinkApprovalFailure.NO_CONNECTION)

            // When
            isOnline.value = true

            // Then
            assertState(
                code = CODE,
                status = ConnectWatchStatus.TYPING,
            )
        }

    @Test
    fun `GIVEN the connection was lost and came back while sending WHEN the code is refused THEN says why`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendCode()
            isOnline.value = false
            isOnline.value = true

            // When
            refuse(WatchLinkApprovalFailure.INVALID_CODE)

            // Then
            assertState(
                code = CODE,
                status = ConnectWatchStatus.INVALID_CODE,
            )
        }

    @Test
    fun `GIVEN the open sheet WHEN dismissing THEN closes only this sheet`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(ConnectWatchUiEvent.OnDismiss)

        // Then
        assertEquals(
            expected = listOf<NavigationCommand>(NavigationCommand.NavigateBackFrom(ConnectWatchNavRoute)),
            actual = commands,
        )
    }

    @Test
    fun `GIVEN the open sheet WHEN dismissing THEN tracks the dismissal`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(ConnectWatchUiEvent.OnDismiss)

        // Then
        assertTracked(AnalyticsEventNames.WATCH_CONNECT_DISMISSED to emptyMap())
    }

    @Test
    fun `GIVEN a connected watch WHEN dismissing the closing sheet THEN tracks no dismissal`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendCode()
            approve()

            // When
            viewModel.onEvent(ConnectWatchUiEvent.OnDismiss)

            // Then
            assertTracked(
                submittedEvent,
                AnalyticsEventNames.WATCH_CONNECTED to emptyMap(),
            )
        }

    @Test
    fun `GIVEN a refused code WHEN the connection is lost and returns THEN still says why it was refused`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendCode()
            refuse(WatchLinkApprovalFailure.TOO_MANY_ATTEMPTS)

            // When
            isOnline.value = false
            isOnline.value = true

            // Then
            assertState(
                code = CODE,
                status = ConnectWatchStatus.TOO_MANY_ATTEMPTS,
            )
        }

    private fun failedEvent(reason: String): Pair<String, Map<String, Any>> =
        AnalyticsEventNames.WATCH_CONNECT_FAILED to mapOf(AnalyticsParams.REASON to reason)

    private fun type(text: String) {
        viewModel.onEvent(ConnectWatchUiEvent.OnCodeChange(text))
    }

    private fun sendCode() {
        type(CODE)
        viewModel.onEvent(ConnectWatchUiEvent.OnConnectClick)
    }

    private fun approve() {
        answers.trySend(WatchLinkApprovalResult.Approved(DEVICE_NAME))
    }

    private fun refuse(failure: WatchLinkApprovalFailure) {
        answers.trySend(WatchLinkApprovalResult.Refused(failure))
    }

    private fun assertState(
        code: String,
        status: ConnectWatchStatus,
    ) {
        assertEquals(
            expected = ConnectWatchUiState(
                code = code,
                status = status,
            ),
            actual = viewModel.uiState.value,
        )
    }

    private fun assertTracked(vararg events: Pair<String, Map<String, Any>>) {
        assertEquals(
            expected = events.toList(),
            actual = tracked,
        )
    }

    private fun assertNothingSent() {
        assertEquals(
            expected = emptyList(),
            actual = sentCodes,
        )
        assertTracked()
    }

    private fun TestScope.prepareScenario(isInitiallyOnline: Boolean = true) {
        isOnline = MutableStateFlow(isInitiallyOnline)
        val navigator = Navigator()
        backgroundScope.launch { navigator.commands.collect(commands::add) }
        viewModel = ConnectWatchViewModel(
            approveWatchLink = ApproveWatchLink { code ->
                sentCodes += code
                answers.receive()
            },
            navigator = navigator,
            networkConnectivityObserver = NetworkConnectivityObserver { isOnline },
            trackEvent = TrackEvent { name, params -> tracked += name to params },
        )
        backgroundScope.launch { viewModel.uiAction.collect(actions::add) }
    }

    private companion object {
        const val CODE = "K7M2QD"
        const val OTHER_CODE = "AAAAAA"
        const val DEVICE_NAME = "Pixel Watch 3"
    }
}
