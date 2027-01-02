package com.quare.bibleplanner.feature.connectiontrouble.presentation.viewmodel

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.connection.domain.model.ConnectionTrouble
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.LoginNavRoute
import com.quare.bibleplanner.core.user.domain.service.SessionLossRecorder
import com.quare.bibleplanner.feature.connectiontrouble.presentation.model.ConnectionNoticeUiEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class ConnectionNoticeViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val trouble = MutableStateFlow<ConnectionTrouble?>(null)
    private val memory = ConnectionNoticeMemory()
    private val trackedEvents = mutableListOf<Pair<String, Map<String, Any>>>()
    private val commands = mutableListOf<Any>()
    private lateinit var navigator: Navigator
    private val sessionLossRecorder = FakeSessionLossRecorder()
    private lateinit var viewModel: ConnectionNoticeViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN a server in trouble WHEN it starts THEN tells it for a while and hides`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        trouble.value = createTrouble(ConnectionFailureCause.SERVER)
        val shown = viewModel.uiState.value.cause
        advanceTimeBy(11.seconds)

        // Then
        assertEquals(ConnectionFailureCause.SERVER, shown)
        assertNull(viewModel.uiState.value.cause)
        assertEquals(listOf("connection_trouble_shown" to mapOf<String, Any>("reason" to "server")), trackedEvents)
    }

    @Test
    fun `GIVEN a trouble already told WHEN its cause changes THEN stays quiet`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        trouble.value = createTrouble(ConnectionFailureCause.UNCONFIRMED)
        advanceTimeBy(11.seconds)

        // When
        trouble.value = createTrouble(ConnectionFailureCause.SERVER)
        runCurrent()

        // Then
        assertNull(viewModel.uiState.value.cause)
    }

    @Test
    fun `GIVEN a trouble that ended WHEN another starts THEN tells the new one`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        trouble.value = createTrouble(ConnectionFailureCause.SERVER)
        trouble.value = null

        // When
        trouble.value = createTrouble(ConnectionFailureCause.SERVER)

        // Then
        assertEquals(ConnectionFailureCause.SERVER, viewModel.uiState.value.cause)
    }

    @Test
    fun `GIVEN no internet WHEN it is the trouble THEN stays quiet`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        trouble.value = createTrouble(ConnectionFailureCause.OFFLINE)
        runCurrent()

        // Then
        assertNull(viewModel.uiState.value.cause)
        assertEquals(emptyList(), trackedEvents)
    }

    @Test
    fun `GIVEN the notice on screen WHEN asking about it THEN opens the page with its cause`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            trouble.value = createTrouble(ConnectionFailureCause.SERVER)

            // When
            viewModel.onEvent(ConnectionNoticeUiEvent.OnUnderstandClick)
            runCurrent()

            // Then
            assertEquals("connection_trouble_opened", trackedEvents.last().first)
            assertNull(viewModel.uiState.value.cause)
            assertEquals(1, commands.size)
        }

    @Test
    fun `GIVEN a session that ended by itself WHEN logging in from the notice THEN hides it and opens the login`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sessionLossRecorder.recordLost()
            runCurrent()
            val wasShown = viewModel.uiState.value.isSessionLost

            // When
            viewModel.onEvent(ConnectionNoticeUiEvent.OnLoginClick)
            runCurrent()

            // Then
            assertTrue(wasShown)
            assertFalse(viewModel.uiState.value.isSessionLost)
            assertEquals(
                listOf<Any>(NavigationCommand.Navigate(LoginNavRoute(notifyResultViaSnackbar = true))),
                commands,
            )
        }

    @Test
    fun `GIVEN a lost session already told WHEN the root is created again THEN stays quiet`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sessionLossRecorder.recordLost()
            runCurrent()

            // When
            val recreated = createViewModel()
            runCurrent()

            // Then
            assertTrue(viewModel.uiState.value.isSessionLost)
            assertFalse(recreated.uiState.value.isSessionLost)
        }

    @Test
    fun `GIVEN an outage a screen already tells WHEN the person leaves it THEN the notice tells it then`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(ConnectionNoticeUiEvent.OnFailureScreenChange(isShown = true))
            trouble.value = createTrouble(ConnectionFailureCause.SERVER)
            runCurrent()
            val causeMeanwhile = viewModel.uiState.value.cause

            // When
            viewModel.onEvent(ConnectionNoticeUiEvent.OnFailureScreenChange(isShown = false))
            runCurrent()

            // Then
            assertNull(causeMeanwhile)
            assertEquals(ConnectionFailureCause.SERVER, viewModel.uiState.value.cause)
            assertEquals(1, trackedEvents.size)
        }

    private fun createTrouble(cause: ConnectionFailureCause): ConnectionTrouble = ConnectionTrouble(
        cause = cause,
        lastAttemptAtMillis = 0L,
    )

    private fun createViewModel(): ConnectionNoticeViewModel = ConnectionNoticeViewModel(
        memory = memory,
        navigator = navigator,
        observeConnectionTrouble = { trouble },
        sessionLossRecorder = sessionLossRecorder,
        trackEvent = { name, params -> trackedEvents += name to params },
    )

    private fun TestScope.prepareScenario() {
        navigator = Navigator()
        backgroundScope.launch { navigator.commands.collect { commands += it } }
        viewModel = createViewModel()
    }
}

private class FakeSessionLossRecorder : SessionLossRecorder {
    override val isSessionLost = MutableStateFlow(false)

    override fun recordLost() {
        isSessionLost.value = true
    }

    override fun recordSignedIn() {
        isSessionLost.value = false
    }
}
