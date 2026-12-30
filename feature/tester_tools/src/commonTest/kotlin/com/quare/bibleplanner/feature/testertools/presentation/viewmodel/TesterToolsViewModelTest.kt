package com.quare.bibleplanner.feature.testertools.presentation.viewmodel

import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.TesterToolsNavRoute
import com.quare.bibleplanner.feature.testertools.domain.model.TesterAction
import com.quare.bibleplanner.feature.testertools.domain.model.TesterActionFailure
import com.quare.bibleplanner.feature.testertools.domain.model.TesterActionResult
import com.quare.bibleplanner.feature.testertools.domain.model.TesterQuota
import com.quare.bibleplanner.feature.testertools.domain.model.TesterQuotaUsageModel
import com.quare.bibleplanner.feature.testertools.presentation.model.TesterToolsMessage
import com.quare.bibleplanner.feature.testertools.presentation.model.TesterToolsStatus
import com.quare.bibleplanner.feature.testertools.presentation.model.TesterToolsUiAction
import com.quare.bibleplanner.feature.testertools.presentation.model.TesterToolsUiEvent
import com.quare.bibleplanner.feature.testertools.presentation.model.TesterToolsUiState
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
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class TesterToolsViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val sentActions = mutableListOf<TesterAction>()
    private val answers = Channel<TesterActionResult>(Channel.UNLIMITED)
    private val tracked = mutableListOf<Pair<String, Map<String, Any>>>()
    private val commands = mutableListOf<NavigationCommand>()
    private val actions = mutableListOf<TesterToolsUiAction>()
    private val loadedQuotas = listOf(
        TesterQuotaUsageModel(
            quota = TesterQuota.DAY_STUDY,
            used = 1,
            limit = 3,
        ),
        TesterQuotaUsageModel(
            quota = TesterQuota.CHAT,
            used = 4,
            limit = 10,
        ),
    )
    private val changedQuotas = listOf(
        TesterQuotaUsageModel(
            quota = TesterQuota.DAY_STUDY,
            used = 3,
            limit = 3,
        ),
        TesterQuotaUsageModel(
            quota = TesterQuota.CHAT,
            used = 0,
            limit = 10,
        ),
    )
    private lateinit var isOnline: MutableStateFlow<Boolean>
    private lateinit var isPro: MutableStateFlow<Boolean>
    private lateinit var viewModel: TesterToolsViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN a screen just opened WHEN reading its state THEN it is loading and asked the server for the status`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(loadAnswer = null)

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(
                expected = TesterToolsUiState(
                    status = TesterToolsStatus.LOADING,
                    isProAccount = false,
                    quotas = emptyList(),
                ),
                actual = state,
            )
            assertSent(TesterAction.ReadStatus)
        }

    @Test
    fun `GIVEN a load on its way WHEN the server answers the allowances THEN it is ready and shows them`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(loadAnswer = null)

            // When
            answers.trySend(TesterActionResult.Done(loadedQuotas))

            // Then
            assertState(
                status = TesterToolsStatus.READY,
                quotas = loadedQuotas,
            )
            assertEquals(
                expected = emptyList(),
                actual = actions,
            )
        }

    @Test
    fun `GIVEN a load on its way WHEN the server says the account is not a test one THEN the screen says so`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(loadAnswer = null)

            // When
            answers.trySend(TesterActionResult.Refused(TesterActionFailure.NOT_A_TEST_ACCOUNT))

            // Then
            assertState(
                status = TesterToolsStatus.NOT_A_TEST_ACCOUNT,
                quotas = emptyList(),
            )
        }

    @Test
    fun `GIVEN a load on its way WHEN it fails for the missing connection THEN the load failed`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(loadAnswer = null)

            // When
            answers.trySend(TesterActionResult.Refused(TesterActionFailure.NO_CONNECTION))

            // Then
            assertState(
                status = TesterToolsStatus.FAILED,
                quotas = emptyList(),
            )
        }

    @Test
    fun `GIVEN a load on its way WHEN the server is unavailable THEN the load failed`() = runTest(testDispatcher) {
        // Given
        prepareScenario(loadAnswer = null)

        // When
        answers.trySend(TesterActionResult.Refused(TesterActionFailure.UNAVAILABLE))

        // Then
        assertState(
            status = TesterToolsStatus.FAILED,
            quotas = emptyList(),
        )
    }

    @Test
    fun `GIVEN an account that is not a test one WHEN clicking every action THEN none is offered nor sent`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(loadAnswer = TesterActionResult.Refused(TesterActionFailure.NOT_A_TEST_ACCOUNT))

            // When
            viewModel.onEvent(TesterToolsUiEvent.OnResetClick(TesterQuota.CHAT))
            viewModel.onEvent(TesterToolsUiEvent.OnExhaustClick(TesterQuota.DAY_STUDY))
            viewModel.onEvent(TesterToolsUiEvent.OnResetAllClick)

            // Then
            assertFalse(viewModel.uiState.value.areActionsEnabled)
            assertSent(TesterAction.ReadStatus)
            assertEquals(
                expected = emptyList(),
                actual = actions,
            )
        }

    @Test
    fun `GIVEN a load that failed WHEN retrying THEN it is loading and asks the server again`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(loadAnswer = TesterActionResult.Refused(TesterActionFailure.UNAVAILABLE))

            // When
            viewModel.onEvent(TesterToolsUiEvent.OnRetryClick)

            // Then
            assertState(
                status = TesterToolsStatus.LOADING,
                quotas = emptyList(),
            )
            assertSent(TesterAction.ReadStatus, TesterAction.ReadStatus)
        }

    @Test
    fun `GIVEN a retry on its way WHEN the server answers the allowances THEN it is ready and shows them`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(loadAnswer = TesterActionResult.Refused(TesterActionFailure.NO_CONNECTION))
            viewModel.onEvent(TesterToolsUiEvent.OnRetryClick)

            // When
            answers.trySend(TesterActionResult.Done(loadedQuotas))

            // Then
            assertState(
                status = TesterToolsStatus.READY,
                quotas = loadedQuotas,
            )
        }

    @Test
    fun `GIVEN the allowances on screen WHEN retrying THEN asks the server nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(TesterToolsUiEvent.OnRetryClick)

        // Then
        assertState(
            status = TesterToolsStatus.READY,
            quotas = loadedQuotas,
        )
        assertSent(TesterAction.ReadStatus)
    }

    @Test
    fun `GIVEN a load on its way WHEN retrying THEN asks the server nothing more`() = runTest(testDispatcher) {
        // Given
        prepareScenario(loadAnswer = null)

        // When
        viewModel.onEvent(TesterToolsUiEvent.OnRetryClick)

        // Then
        assertState(
            status = TesterToolsStatus.LOADING,
            quotas = emptyList(),
        )
        assertSent(TesterAction.ReadStatus)
    }

    @Test
    fun `GIVEN an account that is not a test one WHEN retrying THEN asks the server nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(loadAnswer = TesterActionResult.Refused(TesterActionFailure.NOT_A_TEST_ACCOUNT))

            // When
            viewModel.onEvent(TesterToolsUiEvent.OnRetryClick)

            // Then
            assertState(
                status = TesterToolsStatus.NOT_A_TEST_ACCOUNT,
                quotas = emptyList(),
            )
            assertSent(TesterAction.ReadStatus)
        }

    @Test
    fun `GIVEN the allowances on screen WHEN resetting one THEN it is working and asks the server to reset it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(TesterToolsUiEvent.OnResetClick(TesterQuota.CHAT))

            // Then
            assertState(
                status = TesterToolsStatus.WORKING,
                quotas = loadedQuotas,
            )
            assertSent(TesterAction.ReadStatus, TesterAction.Reset(TesterQuota.CHAT))
        }

    @Test
    fun `GIVEN a reset on its way WHEN the server answers THEN shows what it answered and says it was reset`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(TesterToolsUiEvent.OnResetClick(TesterQuota.CHAT))

            // When
            answers.trySend(TesterActionResult.Done(changedQuotas))

            // Then
            assertState(
                status = TesterToolsStatus.READY,
                quotas = changedQuotas,
            )
            assertEquals(
                expected = listOf<TesterToolsUiAction>(TesterToolsUiAction.ShowMessage(TesterToolsMessage.QUOTA_RESET)),
                actual = actions,
            )
        }

    @Test
    fun `GIVEN the allowances on screen WHEN spending one THEN it is working and asks the server to exhaust it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(TesterToolsUiEvent.OnExhaustClick(TesterQuota.DAY_STUDY))

            // Then
            assertState(
                status = TesterToolsStatus.WORKING,
                quotas = loadedQuotas,
            )
            assertSent(TesterAction.ReadStatus, TesterAction.Exhaust(TesterQuota.DAY_STUDY))
        }

    @Test
    fun `GIVEN an allowance being spent WHEN the server answers THEN shows what it answered and says it was spent`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(TesterToolsUiEvent.OnExhaustClick(TesterQuota.DAY_STUDY))

            // When
            answers.trySend(TesterActionResult.Done(changedQuotas))

            // Then
            assertState(
                status = TesterToolsStatus.READY,
                quotas = changedQuotas,
            )
            assertEquals(
                expected = listOf<TesterToolsUiAction>(
                    TesterToolsUiAction.ShowMessage(TesterToolsMessage.QUOTA_EXHAUSTED),
                ),
                actual = actions,
            )
        }

    @Test
    fun `GIVEN the allowances on screen WHEN resetting all THEN it is working and asks the server to reset all`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(TesterToolsUiEvent.OnResetAllClick)

            // Then
            assertState(
                status = TesterToolsStatus.WORKING,
                quotas = loadedQuotas,
            )
            assertSent(TesterAction.ReadStatus, TesterAction.ResetAll)
        }

    @Test
    fun `GIVEN a reset of all on its way WHEN the server answers THEN shows the answer and says all were reset`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(TesterToolsUiEvent.OnResetAllClick)

            // When
            answers.trySend(TesterActionResult.Done(changedQuotas))

            // Then
            assertState(
                status = TesterToolsStatus.READY,
                quotas = changedQuotas,
            )
            assertEquals(
                expected = listOf<TesterToolsUiAction>(
                    TesterToolsUiAction.ShowMessage(TesterToolsMessage.ALL_QUOTAS_RESET),
                ),
                actual = actions,
            )
        }

    @Test
    fun `GIVEN a change on its way WHEN it fails for no connection THEN keeps the allowances and says it failed`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(TesterToolsUiEvent.OnResetClick(TesterQuota.CHAT))

            // When
            answers.trySend(TesterActionResult.Refused(TesterActionFailure.NO_CONNECTION))

            // Then
            assertState(
                status = TesterToolsStatus.READY,
                quotas = loadedQuotas,
            )
            assertEquals(
                expected = listOf<TesterToolsUiAction>(
                    TesterToolsUiAction.ShowMessage(TesterToolsMessage.ACTION_FAILED),
                ),
                actual = actions,
            )
        }

    @Test
    fun `GIVEN a change on its way WHEN the server is unavailable THEN keeps the allowances and says it failed`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(TesterToolsUiEvent.OnExhaustClick(TesterQuota.DAY_STUDY))

            // When
            answers.trySend(TesterActionResult.Refused(TesterActionFailure.UNAVAILABLE))

            // Then
            assertState(
                status = TesterToolsStatus.READY,
                quotas = loadedQuotas,
            )
            assertEquals(
                expected = listOf<TesterToolsUiAction>(
                    TesterToolsUiAction.ShowMessage(TesterToolsMessage.ACTION_FAILED),
                ),
                actual = actions,
            )
        }

    @Test
    fun `GIVEN a change on its way WHEN the account is no longer a test one THEN the screen says so with no message`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(TesterToolsUiEvent.OnResetAllClick)

            // When
            answers.trySend(TesterActionResult.Refused(TesterActionFailure.NOT_A_TEST_ACCOUNT))

            // Then
            assertEquals(
                expected = TesterToolsStatus.NOT_A_TEST_ACCOUNT,
                actual = viewModel.uiState.value.status,
            )
            assertEquals(
                expected = emptyList(),
                actual = actions,
            )
        }

    @Test
    fun `GIVEN a reset on its way WHEN the account is no longer a test one THEN removes the allowances on screen`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(TesterToolsUiEvent.OnResetClick(TesterQuota.CHAT))

            // When
            answers.trySend(TesterActionResult.Refused(TesterActionFailure.NOT_A_TEST_ACCOUNT))

            // Then
            assertState(
                status = TesterToolsStatus.NOT_A_TEST_ACCOUNT,
                quotas = emptyList(),
            )
        }

    @Test
    fun `GIVEN an allowance being spent WHEN the account is no longer a test one THEN removes them with no message`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(TesterToolsUiEvent.OnExhaustClick(TesterQuota.DAY_STUDY))

            // When
            answers.trySend(TesterActionResult.Refused(TesterActionFailure.NOT_A_TEST_ACCOUNT))

            // Then
            assertState(
                status = TesterToolsStatus.NOT_A_TEST_ACCOUNT,
                quotas = emptyList(),
            )
            assertEquals(
                expected = emptyList(),
                actual = actions,
            )
        }

    @Test
    fun `GIVEN a change on its way with no connection WHEN the account is no longer a test one THEN removes them`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(TesterToolsUiEvent.OnResetAllClick)
            isOnline.value = false

            // When
            answers.trySend(TesterActionResult.Refused(TesterActionFailure.NOT_A_TEST_ACCOUNT))

            // Then
            assertState(
                status = TesterToolsStatus.OFFLINE,
                quotas = emptyList(),
            )
        }

    @Test
    fun `GIVEN an account found not to be a test one while offline WHEN the connection returns THEN says so`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(TesterToolsUiEvent.OnResetAllClick)
            isOnline.value = false
            answers.trySend(TesterActionResult.Refused(TesterActionFailure.NOT_A_TEST_ACCOUNT))

            // When
            isOnline.value = true

            // Then
            assertState(
                status = TesterToolsStatus.NOT_A_TEST_ACCOUNT,
                quotas = emptyList(),
            )
            assertSent(TesterAction.ReadStatus, TesterAction.ResetAll)
        }

    @Test
    fun `GIVEN a Pro account whose change was on its way WHEN the account is no longer a test one THEN removes them`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(TesterToolsUiEvent.OnResetClick(TesterQuota.CHAT))
            isPro.value = true

            // When
            answers.trySend(TesterActionResult.Refused(TesterActionFailure.NOT_A_TEST_ACCOUNT))

            // Then
            assertState(
                status = TesterToolsStatus.NOT_A_TEST_ACCOUNT,
                quotas = emptyList(),
                isProAccount = true,
            )
        }

    @Test
    fun `GIVEN a change that failed WHEN clicking again THEN asks the server again`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        viewModel.onEvent(TesterToolsUiEvent.OnResetClick(TesterQuota.CHAT))
        answers.trySend(TesterActionResult.Refused(TesterActionFailure.UNAVAILABLE))

        // When
        viewModel.onEvent(TesterToolsUiEvent.OnResetClick(TesterQuota.CHAT))

        // Then
        assertState(
            status = TesterToolsStatus.WORKING,
            quotas = loadedQuotas,
        )
        assertSent(TesterAction.ReadStatus, TesterAction.Reset(TesterQuota.CHAT), TesterAction.Reset(TesterQuota.CHAT))
    }

    @Test
    fun `GIVEN a change on its way WHEN clicking another action THEN the second click is ignored`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(TesterToolsUiEvent.OnResetClick(TesterQuota.CHAT))

            // When
            viewModel.onEvent(TesterToolsUiEvent.OnExhaustClick(TesterQuota.DAY_STUDY))
            viewModel.onEvent(TesterToolsUiEvent.OnResetAllClick)
            viewModel.onEvent(TesterToolsUiEvent.OnResetClick(TesterQuota.CHAT))

            // Then
            assertState(
                status = TesterToolsStatus.WORKING,
                quotas = loadedQuotas,
            )
            assertSent(TesterAction.ReadStatus, TesterAction.Reset(TesterQuota.CHAT))
        }

    @Test
    fun `GIVEN a load on its way WHEN clicking an action THEN the click is ignored`() = runTest(testDispatcher) {
        // Given
        prepareScenario(loadAnswer = null)

        // When
        viewModel.onEvent(TesterToolsUiEvent.OnResetAllClick)

        // Then
        assertState(
            status = TesterToolsStatus.LOADING,
            quotas = emptyList(),
        )
        assertSent(TesterAction.ReadStatus)
    }

    @Test
    fun `GIVEN a load that failed WHEN clicking an action THEN the click is ignored`() = runTest(testDispatcher) {
        // Given
        prepareScenario(loadAnswer = TesterActionResult.Refused(TesterActionFailure.UNAVAILABLE))

        // When
        viewModel.onEvent(TesterToolsUiEvent.OnResetAllClick)

        // Then
        assertState(
            status = TesterToolsStatus.FAILED,
            quotas = emptyList(),
        )
        assertSent(TesterAction.ReadStatus)
    }

    @Test
    fun `GIVEN a Pro test account WHEN reading the screen THEN still shows the allowances with the actions disabled`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isInitiallyPro = true)

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(
                expected = TesterToolsUiState(
                    status = TesterToolsStatus.READY,
                    isProAccount = true,
                    quotas = loadedQuotas,
                ),
                actual = state,
            )
            assertFalse(state.areActionsEnabled)
        }

    @Test
    fun `GIVEN a Pro test account WHEN clicking every action THEN no change is sent`() = runTest(testDispatcher) {
        // Given
        prepareScenario(isInitiallyPro = true)

        // When
        viewModel.onEvent(TesterToolsUiEvent.OnResetClick(TesterQuota.CHAT))
        viewModel.onEvent(TesterToolsUiEvent.OnExhaustClick(TesterQuota.DAY_STUDY))
        viewModel.onEvent(TesterToolsUiEvent.OnResetAllClick)

        // Then
        assertState(
            status = TesterToolsStatus.READY,
            quotas = loadedQuotas,
            isProAccount = true,
        )
        assertSent(TesterAction.ReadStatus)
        assertEquals(
            expected = emptyList(),
            actual = actions,
        )
    }

    @Test
    fun `GIVEN a free test account WHEN reading the screen THEN the actions are enabled`() = runTest(testDispatcher) {
        // Given
        prepareScenario(isInitiallyPro = false)

        // When
        val state = viewModel.uiState.value

        // Then
        assertEquals(
            expected = TesterToolsUiState(
                status = TesterToolsStatus.READY,
                isProAccount = false,
                quotas = loadedQuotas,
            ),
            actual = state,
        )
        assertTrue(state.areActionsEnabled)
    }

    @Test
    fun `GIVEN a Pro account on screen WHEN it becomes free THEN the actions are enabled`() = runTest(testDispatcher) {
        // Given
        prepareScenario(isInitiallyPro = true)

        // When
        isPro.value = false

        // Then
        assertState(
            status = TesterToolsStatus.READY,
            quotas = loadedQuotas,
            isProAccount = false,
        )
        assertTrue(viewModel.uiState.value.areActionsEnabled)
    }

    @Test
    fun `GIVEN a free account on screen WHEN it becomes Pro THEN the actions are disabled and the allowances stay`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            isPro.value = true

            // Then
            assertState(
                status = TesterToolsStatus.READY,
                quotas = loadedQuotas,
                isProAccount = true,
            )
            assertFalse(viewModel.uiState.value.areActionsEnabled)
        }

    @Test
    fun `GIVEN the allowances on screen WHEN the connection is lost THEN it is offline and keeps the allowances`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            isOnline.value = false

            // Then
            assertState(
                status = TesterToolsStatus.OFFLINE,
                quotas = loadedQuotas,
            )
            assertFalse(viewModel.uiState.value.areActionsEnabled)
        }

    @Test
    fun `GIVEN the device offline WHEN clicking every action THEN no change is sent`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        isOnline.value = false

        // When
        viewModel.onEvent(TesterToolsUiEvent.OnResetClick(TesterQuota.CHAT))
        viewModel.onEvent(TesterToolsUiEvent.OnExhaustClick(TesterQuota.DAY_STUDY))
        viewModel.onEvent(TesterToolsUiEvent.OnResetAllClick)

        // Then
        assertState(
            status = TesterToolsStatus.OFFLINE,
            quotas = loadedQuotas,
        )
        assertSent(TesterAction.ReadStatus)
        assertEquals(
            expected = emptyList(),
            actual = actions,
        )
    }

    @Test
    fun `GIVEN allowances shown before the connection was lost WHEN it returns THEN they are ready with no new load`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            isOnline.value = false

            // When
            isOnline.value = true

            // Then
            assertState(
                status = TesterToolsStatus.READY,
                quotas = loadedQuotas,
            )
            assertSent(TesterAction.ReadStatus)
        }

    @Test
    fun `GIVEN a change on its way WHEN the connection is lost THEN it is still working`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        viewModel.onEvent(TesterToolsUiEvent.OnResetClick(TesterQuota.CHAT))

        // When
        isOnline.value = false

        // Then
        assertState(
            status = TesterToolsStatus.WORKING,
            quotas = loadedQuotas,
        )
    }

    @Test
    fun `GIVEN a change on its way with no connection WHEN the server answers THEN it is offline with the answer`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(TesterToolsUiEvent.OnResetClick(TesterQuota.CHAT))
            isOnline.value = false

            // When
            answers.trySend(TesterActionResult.Done(changedQuotas))

            // Then
            assertState(
                status = TesterToolsStatus.OFFLINE,
                quotas = changedQuotas,
            )
            assertEquals(
                expected = listOf<TesterToolsUiAction>(TesterToolsUiAction.ShowMessage(TesterToolsMessage.QUOTA_RESET)),
                actual = actions,
            )
        }

    @Test
    fun `GIVEN a change answered while offline WHEN the connection returns THEN it is ready with the answer`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(TesterToolsUiEvent.OnResetClick(TesterQuota.CHAT))
            isOnline.value = false
            answers.trySend(TesterActionResult.Done(changedQuotas))

            // When
            isOnline.value = true

            // Then
            assertState(
                status = TesterToolsStatus.READY,
                quotas = changedQuotas,
            )
            assertSent(TesterAction.ReadStatus, TesterAction.Reset(TesterQuota.CHAT))
        }

    @Test
    fun `GIVEN a load on its way WHEN the connection is lost THEN it is still loading`() = runTest(testDispatcher) {
        // Given
        prepareScenario(loadAnswer = null)

        // When
        isOnline.value = false

        // Then
        assertState(
            status = TesterToolsStatus.LOADING,
            quotas = emptyList(),
        )
    }

    @Test
    fun `GIVEN a load on its way with no connection WHEN the server answers THEN it is offline with the allowances`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(loadAnswer = null)
            isOnline.value = false

            // When
            answers.trySend(TesterActionResult.Done(loadedQuotas))

            // Then
            assertState(
                status = TesterToolsStatus.OFFLINE,
                quotas = loadedQuotas,
            )
        }

    @Test
    fun `GIVEN a load that failed with the connection lost WHEN the connection returns THEN loads again by itself`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(loadAnswer = null)
            isOnline.value = false
            answers.trySend(TesterActionResult.Refused(TesterActionFailure.NO_CONNECTION))

            // When
            isOnline.value = true

            // Then
            assertState(
                status = TesterToolsStatus.LOADING,
                quotas = emptyList(),
            )
            assertSent(TesterAction.ReadStatus, TesterAction.ReadStatus)
        }

    @Test
    fun `GIVEN a load that failed before the connection was lost WHEN it returns THEN loads again by itself`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(loadAnswer = TesterActionResult.Refused(TesterActionFailure.UNAVAILABLE))
            isOnline.value = false

            // When
            isOnline.value = true

            // Then
            assertState(
                status = TesterToolsStatus.LOADING,
                quotas = emptyList(),
            )
            assertSent(TesterAction.ReadStatus, TesterAction.ReadStatus)
        }

    @Test
    fun `GIVEN a load that failed WHEN the connection is lost THEN it is offline`() = runTest(testDispatcher) {
        // Given
        prepareScenario(loadAnswer = TesterActionResult.Refused(TesterActionFailure.NO_CONNECTION))

        // When
        isOnline.value = false

        // Then
        assertState(
            status = TesterToolsStatus.OFFLINE,
            quotas = emptyList(),
        )
        assertSent(TesterAction.ReadStatus)
    }

    @Test
    fun `GIVEN a load tried again as the connection returned WHEN the server answers THEN it is ready with them`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(loadAnswer = TesterActionResult.Refused(TesterActionFailure.NO_CONNECTION))
            isOnline.value = false
            isOnline.value = true

            // When
            answers.trySend(TesterActionResult.Done(loadedQuotas))

            // Then
            assertState(
                status = TesterToolsStatus.READY,
                quotas = loadedQuotas,
            )
        }

    @Test
    fun `GIVEN a screen opened offline whose load failed WHEN reading its state THEN it is offline`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                loadAnswer = TesterActionResult.Refused(TesterActionFailure.NO_CONNECTION),
                isInitiallyOnline = false,
            )

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(
                expected = TesterToolsUiState(
                    status = TesterToolsStatus.OFFLINE,
                    isProAccount = false,
                    quotas = emptyList(),
                ),
                actual = state,
            )
            assertSent(TesterAction.ReadStatus)
        }

    @Test
    fun `GIVEN a screen opened offline whose load failed WHEN the connection returns THEN loads again by itself`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                loadAnswer = TesterActionResult.Refused(TesterActionFailure.NO_CONNECTION),
                isInitiallyOnline = false,
            )

            // When
            isOnline.value = true

            // Then
            assertState(
                status = TesterToolsStatus.LOADING,
                quotas = emptyList(),
            )
            assertSent(TesterAction.ReadStatus, TesterAction.ReadStatus)
        }

    @Test
    fun `GIVEN a screen opened offline whose load failed WHEN retrying THEN asks the server nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                loadAnswer = TesterActionResult.Refused(TesterActionFailure.NO_CONNECTION),
                isInitiallyOnline = false,
            )

            // When
            viewModel.onEvent(TesterToolsUiEvent.OnRetryClick)

            // Then
            assertState(
                status = TesterToolsStatus.OFFLINE,
                quotas = emptyList(),
            )
            assertSent(TesterAction.ReadStatus)
        }

    @Test
    fun `GIVEN a load that failed before the connection was lost WHEN retrying THEN asks the server nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(loadAnswer = TesterActionResult.Refused(TesterActionFailure.UNAVAILABLE))
            isOnline.value = false

            // When
            viewModel.onEvent(TesterToolsUiEvent.OnRetryClick)

            // Then
            assertState(
                status = TesterToolsStatus.OFFLINE,
                quotas = emptyList(),
            )
            assertSent(TesterAction.ReadStatus)
        }

    @Test
    fun `GIVEN a retry clicked with no connection WHEN the connection returns THEN loads again only once`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(loadAnswer = TesterActionResult.Refused(TesterActionFailure.UNAVAILABLE))
            isOnline.value = false
            viewModel.onEvent(TesterToolsUiEvent.OnRetryClick)

            // When
            isOnline.value = true

            // Then
            assertState(
                status = TesterToolsStatus.LOADING,
                quotas = emptyList(),
            )
            assertSent(TesterAction.ReadStatus, TesterAction.ReadStatus)
        }

    @Test
    fun `GIVEN a load that failed and a connection that came back WHEN retrying THEN asks the server again`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                loadAnswer = TesterActionResult.Refused(TesterActionFailure.NO_CONNECTION),
                isInitiallyOnline = false,
            )
            isOnline.value = true
            answers.trySend(TesterActionResult.Refused(TesterActionFailure.UNAVAILABLE))

            // When
            viewModel.onEvent(TesterToolsUiEvent.OnRetryClick)

            // Then
            assertState(
                status = TesterToolsStatus.LOADING,
                quotas = emptyList(),
            )
            assertSent(TesterAction.ReadStatus, TesterAction.ReadStatus, TesterAction.ReadStatus)
        }

    @Test
    fun `GIVEN an account that is not a test one WHEN the connection is lost and returns THEN says so with no load`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(loadAnswer = TesterActionResult.Refused(TesterActionFailure.NOT_A_TEST_ACCOUNT))

            // When
            isOnline.value = false
            isOnline.value = true

            // Then
            assertState(
                status = TesterToolsStatus.NOT_A_TEST_ACCOUNT,
                quotas = emptyList(),
            )
            assertSent(TesterAction.ReadStatus)
        }

    @Test
    fun `GIVEN the screen open WHEN dismissing it THEN navigates back from its route`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(TesterToolsUiEvent.OnDismiss)

        // Then
        assertEquals(
            expected = listOf<NavigationCommand>(NavigationCommand.NavigateBackFrom(TesterToolsNavRoute)),
            actual = commands,
        )
    }

    @Test
    fun `GIVEN the screen open WHEN sending every event THEN tracks nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(loadAnswer = TesterActionResult.Refused(TesterActionFailure.UNAVAILABLE))

        // When
        viewModel.onEvent(TesterToolsUiEvent.OnRetryClick)
        answers.trySend(TesterActionResult.Done(loadedQuotas))
        viewModel.onEvent(TesterToolsUiEvent.OnResetClick(TesterQuota.CHAT))
        answers.trySend(TesterActionResult.Done(changedQuotas))
        viewModel.onEvent(TesterToolsUiEvent.OnExhaustClick(TesterQuota.DAY_STUDY))
        answers.trySend(TesterActionResult.Done(changedQuotas))
        viewModel.onEvent(TesterToolsUiEvent.OnResetAllClick)
        answers.trySend(TesterActionResult.Done(changedQuotas))
        viewModel.onEvent(TesterToolsUiEvent.OnDismiss)

        // Then
        assertEquals(
            expected = emptyList(),
            actual = tracked,
        )
    }

    private fun assertState(
        status: TesterToolsStatus,
        quotas: List<TesterQuotaUsageModel>,
        isProAccount: Boolean = false,
    ) {
        assertEquals(
            expected = TesterToolsUiState(
                status = status,
                isProAccount = isProAccount,
                quotas = quotas,
            ),
            actual = viewModel.uiState.value,
        )
    }

    private fun assertSent(vararg expected: TesterAction) {
        assertEquals(
            expected = expected.toList(),
            actual = sentActions,
        )
    }

    // A null loadAnswer leaves the load of the opening on its way.
    private fun TestScope.prepareScenario(
        loadAnswer: TesterActionResult? = TesterActionResult.Done(loadedQuotas),
        isInitiallyOnline: Boolean = true,
        isInitiallyPro: Boolean = false,
    ) {
        isOnline = MutableStateFlow(isInitiallyOnline)
        isPro = MutableStateFlow(isInitiallyPro)
        loadAnswer?.let(answers::trySend)
        val navigator = Navigator()
        backgroundScope.launch { navigator.commands.collect(commands::add) }
        viewModel = TesterToolsViewModel(
            runTesterAction = { action ->
                sentActions += action
                answers.receive()
            },
            navigator = navigator,
            observeIsProUser = { isPro },
            networkConnectivityObserver = { isOnline },
            trackEvent = { name, params -> tracked += name to params },
        )
        backgroundScope.launch { viewModel.uiAction.collect(actions::add) }
    }
}
