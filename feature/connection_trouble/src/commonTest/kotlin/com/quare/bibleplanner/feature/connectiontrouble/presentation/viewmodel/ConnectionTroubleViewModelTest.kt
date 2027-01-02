package com.quare.bibleplanner.feature.connectiontrouble.presentation.viewmodel

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.connection.domain.model.ConnectionTrouble
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.ConnectionTroubleNavRoute
import com.quare.bibleplanner.feature.connectiontrouble.presentation.model.ConnectionTroubleUiAction
import com.quare.bibleplanner.feature.connectiontrouble.presentation.model.ConnectionTroubleUiEvent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class ConnectionTroubleViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val trouble = MutableStateFlow<ConnectionTrouble?>(null)
    private val actions = mutableListOf<ConnectionTroubleUiAction>()
    private val navigator = Navigator()
    private val fixed = MutableSharedFlow<Unit>()
    private val trackedEvents = mutableListOf<String>()
    private lateinit var checkResult: CompletableDeferred<Result<Unit>>
    private lateinit var viewModel: ConnectionTroubleViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN one failed screen WHEN opening the page THEN keeps its cause without an outage`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(cause = ConnectionFailureCause.SERVER)

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(ConnectionFailureCause.SERVER, state.cause)
            assertTrue(state.isSignedIn)
        }

    @Test
    fun `GIVEN an outage WHEN it ends with the page open THEN says everything works again`() = runTest(testDispatcher) {
        // Given
        prepareScenario(cause = ConnectionFailureCause.SERVER)
        trouble.value = ConnectionTrouble(
            cause = ConnectionFailureCause.SERVER,
            lastAttemptAtMillis = 42L,
        )

        // When
        trouble.value = null

        // Then
        assertNull(viewModel.uiState.value.cause)
        assertEquals(42L, viewModel.uiState.value.lastAttemptAtMillis)
    }

    @Test
    fun `GIVEN a page standing still WHEN the connection is found working THEN says everything works again`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(cause = ConnectionFailureCause.SERVER)
            checkResult.complete(Result.success(Unit))

            // When
            fixed.emit(Unit)

            // Then
            assertNull(viewModel.uiState.value.cause)
        }

    @Test
    fun `GIVEN a server still down WHEN trying again THEN waits for the answer and keeps the cause`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(cause = ConnectionFailureCause.SERVER)

            // When
            viewModel.onEvent(ConnectionTroubleUiEvent.OnRetryClick)
            val isRetrying = viewModel.uiState.value.isRetrying
            checkResult.complete(Result.failure(IllegalStateException("504")))

            // Then
            assertTrue(isRetrying)
            assertFalse(viewModel.uiState.value.isRetrying)
            assertEquals(ConnectionFailureCause.SERVER, viewModel.uiState.value.cause)
        }

    @Test
    fun `GIVEN a server back up WHEN trying again THEN says everything works again`() = runTest(testDispatcher) {
        // Given
        prepareScenario(cause = ConnectionFailureCause.SERVER)

        // When
        viewModel.onEvent(ConnectionTroubleUiEvent.OnRetryClick)
        checkResult.complete(Result.success(Unit))

        // Then
        assertNull(viewModel.uiState.value.cause)
    }

    @Test
    fun `GIVEN a clock set right WHEN coming back from the settings THEN says it works again without tracking`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(cause = ConnectionFailureCause.WRONG_CLOCK)
            checkResult.complete(Result.success(Unit))

            // When
            viewModel.onEvent(ConnectionTroubleUiEvent.OnReturnFromFix)

            // Then
            assertNull(viewModel.uiState.value.cause)
            assertEquals(emptyList(), trackedEvents)
        }

    @Test
    fun `GIVEN a wrong clock WHEN asking to fix it THEN the screen opens the fix`() = runTest(testDispatcher) {
        // Given
        prepareScenario(cause = ConnectionFailureCause.WRONG_CLOCK)

        // When
        viewModel.onEvent(ConnectionTroubleUiEvent.OnFixClick)

        // Then
        assertEquals(
            listOf<ConnectionTroubleUiAction>(ConnectionTroubleUiAction.OpenFix(ConnectionFailureCause.WRONG_CLOCK)),
            actions,
        )
    }

    @Test
    fun `GIVEN the page open WHEN dismissing it THEN closes it and tracks it`() = runTest(testDispatcher) {
        // Given
        prepareScenario(cause = ConnectionFailureCause.SERVER)
        val closed = mutableListOf<Any>()
        backgroundScope.launch { navigator.commands.collect { command -> closed += command } }

        // When
        viewModel.onEvent(ConnectionTroubleUiEvent.OnDismiss)

        // Then
        assertEquals(1, closed.size)
        assertEquals(listOf("connection_trouble_dismissed"), trackedEvents)
    }

    private fun TestScope.prepareScenario(cause: ConnectionFailureCause) {
        checkResult = CompletableDeferred()
        viewModel = ConnectionTroubleViewModel(
            route = ConnectionTroubleNavRoute(causeName = cause.name),
            checkConnection = { checkResult.await() },
            navigator = navigator,
            isSignedOut = { false },
            observeConnectionTrouble = { trouble },
            observeConnectionFixed = { _, _ -> fixed },
            trackEvent = { name, _ -> trackedEvents += name },
        )
        backgroundScope.launch { viewModel.uiAction.collect { actions += it } }
    }
}
