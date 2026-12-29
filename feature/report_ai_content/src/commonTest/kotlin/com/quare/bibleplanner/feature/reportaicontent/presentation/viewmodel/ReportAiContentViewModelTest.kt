package com.quare.bibleplanner.feature.reportaicontent.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportFailure
import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportModel
import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportReason
import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportResult
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.aicontent.AiContentSource
import com.quare.bibleplanner.core.model.route.LoginNavRoute
import com.quare.bibleplanner.core.model.route.ReportAiContentNavRoute
import com.quare.bibleplanner.core.model.support.SupportContact
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarController
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarMessage
import com.quare.bibleplanner.core.presentation.testing.ViewModelTestStore
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.feature.reportaicontent.presentation.factory.ReportMailtoFactory
import com.quare.bibleplanner.feature.reportaicontent.presentation.model.ReportAiContentUiAction
import com.quare.bibleplanner.feature.reportaicontent.presentation.model.ReportAiContentUiEvent
import com.quare.bibleplanner.feature.reportaicontent.presentation.model.ReportAiContentUiState
import com.quare.bibleplanner.feature.reportaicontent.presentation.model.ReportEmailTexts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class ReportAiContentViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val viewModelStore = ViewModelTestStore(testDispatcher)
    private val route = ReportAiContentNavRoute(
        source = AiContentSource.DAY_STUDY,
        reference = "Genesis 1-3",
        content = CONTENT,
    )
    private val openedState = ReportAiContentUiState(
        source = AiContentSource.DAY_STUDY,
        reference = "Genesis 1-3",
        content = CONTENT,
        selectedReason = null,
        comment = "",
        isSending = false,
        failure = null,
    )
    private val filledState = openedState.copy(
        selectedReason = AiContentReportReason.WRONG,
        comment = COMMENT,
    )
    private val sentReports = mutableListOf<AiContentReportModel>()
    private val answers = Channel<AiContentReportResult>(Channel.UNLIMITED)
    private val tracked = mutableListOf<Pair<String, Map<String, Any>>>()
    private val commands = mutableListOf<NavigationCommand>()
    private val actions = mutableListOf<ReportAiContentUiAction>()
    private val messages = mutableListOf<AppSnackbarMessage>()
    private lateinit var viewModel: ReportAiContentViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN a text of the AI WHEN the form opens THEN shows it with no reason and an empty comment`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(
                expected = openedState,
                actual = state,
            )
        }

    @Test
    fun `GIVEN the open form WHEN choosing a reason THEN shows it chosen`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        chooseReason(AiContentReportReason.OFFENSIVE)

        // Then
        assertState(openedState.copy(selectedReason = AiContentReportReason.OFFENSIVE))
    }

    @Test
    fun `GIVEN the open form WHEN choosing a reason THEN tracks the place and the reason`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        chooseReason(AiContentReportReason.OFFENSIVE)

        // Then
        assertEquals(
            expected = listOf<Pair<String, Map<String, Any>>>(
                "ai_content_report_reason_selected" to mapOf(
                    "source" to "day_study",
                    "reason" to "offensive",
                ),
            ),
            actual = tracked,
        )
    }

    @Test
    fun `GIVEN a chosen reason WHEN choosing another THEN keeps only the last`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        chooseReason(AiContentReportReason.OFFENSIVE)

        // When
        chooseReason(AiContentReportReason.OTHER)

        // Then
        assertState(openedState.copy(selectedReason = AiContentReportReason.OTHER))
    }

    @Test
    fun `GIVEN the open form WHEN typing a comment of 1000 characters THEN keeps it whole`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        val comment = "a".repeat(1_000)

        // When
        type(comment)

        // Then
        assertState(openedState.copy(comment = comment))
    }

    @Test
    fun `GIVEN the open form WHEN typing past 1000 characters THEN keeps the first 1000`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        val comment = "a".repeat(1_000)

        // When
        type(comment + "b")

        // Then
        assertState(openedState.copy(comment = comment))
    }

    @Test
    fun `GIVEN no reason WHEN sending THEN sends and tracks nothing`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        type(COMMENT)

        // When
        send()

        // Then
        assertEquals(
            expected = emptyList(),
            actual = sentReports,
        )
        assertEquals(
            expected = emptyList(),
            actual = tracked,
        )
        assertState(openedState.copy(comment = COMMENT))
    }

    @Test
    fun `GIVEN a filled form WHEN sending THEN shows it is sending`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        fill()

        // When
        send()

        // Then
        assertState(filledState.copy(isSending = true))
    }

    @Test
    fun `GIVEN a filled form WHEN sending THEN sends the whole report`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        fill()

        // When
        send()

        // Then
        assertEquals(
            expected = listOf(
                AiContentReportModel(
                    source = AiContentSource.DAY_STUDY,
                    reference = "Genesis 1-3",
                    content = CONTENT,
                    reason = AiContentReportReason.WRONG,
                    comment = COMMENT,
                ),
            ),
            actual = sentReports,
        )
    }

    @Test
    fun `GIVEN a chat about no reading WHEN sending THEN sends the no reading text as the place`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                route = ReportAiContentNavRoute(
                    source = AiContentSource.CHAT,
                    reference = null,
                    content = CONTENT,
                ),
            )
            fill()

            // When
            send()

            // Then
            assertEquals(
                expected = listOf(AiContentSource.CHAT to NO_READING),
                actual = sentReports.map { it.source to it.reference },
            )
        }

    @Test
    fun `GIVEN a report being sent WHEN sending again THEN sends it only once`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        fill()
        send()

        // When
        send()

        // Then
        assertEquals(
            expected = 1,
            actual = sentReports.size,
        )
    }

    @Test
    fun `GIVEN a report being sent WHEN choosing another reason THEN ignores it`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        fill()
        send()
        tracked.clear()

        // When
        chooseReason(AiContentReportReason.OTHER)

        // Then
        assertState(filledState.copy(isSending = true))
        assertEquals(
            expected = emptyList(),
            actual = tracked,
        )
    }

    @Test
    fun `GIVEN a report being sent WHEN it is sent THEN closes its own route`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        fill()
        send()

        // When
        answer(AiContentReportResult.Sent)

        // Then
        assertEquals(
            expected = listOf<NavigationCommand>(NavigationCommand.Close(route)),
            actual = commands,
        )
    }

    @Test
    fun `GIVEN a report being sent WHEN it is sent THEN thanks through the queue of the app`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            fill()
            send()

            // When
            answer(AiContentReportResult.Sent)

            // Then
            val message = assertIs<AppSnackbarMessage.Resource>(messages.single())
            assertEquals(
                expected = "report_ai_content_sent",
                actual = message.key,
            )
        }

    @Test
    fun `GIVEN a report being sent WHEN it is sent THEN tracks the place and the reason`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        fill()
        send()
        tracked.clear()

        // When
        answer(AiContentReportResult.Sent)

        // Then
        assertEquals(
            expected = listOf<Pair<String, Map<String, Any>>>(
                "ai_content_report_sent" to mapOf(
                    "source" to "day_study",
                    "reason" to "wrong",
                ),
            ),
            actual = tracked,
        )
    }

    @Test
    fun `GIVEN a sent report WHEN sending again while it closes THEN sends nothing more`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        fill()
        send()
        answer(AiContentReportResult.Sent)

        // When
        send()

        // Then
        assertEquals(
            expected = 1,
            actual = sentReports.size,
        )
    }

    @Test
    fun `GIVEN a report being sent WHEN it fails THEN shows why and keeps what was typed`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        fill()
        send()

        // When
        fail(AiContentReportFailure.Unavailable)

        // Then
        assertState(filledState.copy(failure = AiContentReportFailure.Unavailable))
    }

    @Test
    fun `GIVEN a report being sent WHEN it fails THEN stays open and thanks for nothing`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        fill()
        send()

        // When
        fail(AiContentReportFailure.NoConnection)

        // Then
        assertEquals(
            expected = emptyList(),
            actual = commands,
        )
        assertEquals(
            expected = emptyList(),
            actual = messages,
        )
    }

    @Test
    fun `GIVEN a comment typed while sending WHEN it fails THEN keeps the last comment`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        fill()
        send()
        type("$COMMENT, and more")

        // When
        fail(AiContentReportFailure.Unavailable)

        // Then
        assertState(
            filledState.copy(
                comment = "$COMMENT, and more",
                failure = AiContentReportFailure.Unavailable,
            ),
        )
    }

    @Test
    fun `GIVEN a report being sent WHEN there is no connection THEN tracks it as offline`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        fill()
        send()
        tracked.clear()

        // When
        fail(AiContentReportFailure.NoConnection)

        // Then
        assertTrackedFailure("offline")
    }

    @Test
    fun `GIVEN a report being sent WHEN the daily limit is reached THEN tracks it as limit_reached`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            fill()
            send()
            tracked.clear()

            // When
            fail(AiContentReportFailure.LimitReached(dailyLimit = 20))

            // Then
            assertTrackedFailure("limit_reached")
        }

    @Test
    fun `GIVEN a report being sent WHEN the session ended THEN tracks it as session_ended`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        fill()
        send()
        tracked.clear()

        // When
        fail(AiContentReportFailure.SessionEnded)

        // Then
        assertTrackedFailure("session_ended")
    }

    @Test
    fun `GIVEN a report being sent WHEN the server is unavailable THEN tracks it as unavailable`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            fill()
            send()
            tracked.clear()

            // When
            fail(AiContentReportFailure.Unavailable)

            // Then
            assertTrackedFailure("unavailable")
        }

    @Test
    fun `GIVEN a failed report WHEN sending again THEN sends it with the failure gone`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        fill()
        send()
        fail(AiContentReportFailure.NoConnection)

        // When
        send()

        // Then
        assertState(filledState.copy(isSending = true))
        assertEquals(
            expected = 2,
            actual = sentReports.size,
        )
    }

    @Test
    fun `GIVEN the daily limit reached WHEN sending again THEN sends nothing and still says so`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            val limitReached = AiContentReportFailure.LimitReached(dailyLimit = 20)
            fill()
            send()
            fail(limitReached)

            // When
            send()

            // Then
            assertEquals(
                expected = 1,
                actual = sentReports.size,
            )
            assertState(filledState.copy(failure = limitReached))
        }

    @Test
    fun `GIVEN the daily limit reached WHEN writing to support THEN opens an email with the report`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            fill()
            send()
            fail(AiContentReportFailure.LimitReached(dailyLimit = 20))

            // When
            viewModel.onEvent(ReportAiContentUiEvent.OnWriteToSupportClick)

            // Then
            val action = assertIs<ReportAiContentUiAction.OpenEmail>(actions.single())
            assertEquals(
                expected = SupportContact.EMAIL,
                actual = action.address,
            )
            assertTrue(action.mailto.startsWith("mailto:${SupportContact.EMAIL}?"))
            assertContains(action.mailto, "Genesis 1-3")
            assertContains(action.mailto, AiContentReportReason.WRONG.name)
            assertContains(action.mailto, COMMENT)
            assertContains(action.mailto, CONTENT)
        }

    @Test
    fun `GIVEN the daily limit reached WHEN writing to support THEN tracks only the place`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        fill()
        send()
        fail(AiContentReportFailure.LimitReached(dailyLimit = 20))
        tracked.clear()

        // When
        viewModel.onEvent(ReportAiContentUiEvent.OnWriteToSupportClick)

        // Then
        assertTrackedOnlySource("ai_content_report_email_opened")
    }

    @Test
    fun `GIVEN no email app WHEN copying the address THEN copies the one of the support`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(ReportAiContentUiEvent.OnCopyAddressClick)

        // Then
        assertEquals(
            expected = listOf<ReportAiContentUiAction>(ReportAiContentUiAction.CopyAddress(SupportContact.EMAIL)),
            actual = actions,
        )
    }

    @Test
    fun `GIVEN no email app WHEN copying the address THEN tracks only the place`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(ReportAiContentUiEvent.OnCopyAddressClick)

        // Then
        assertTrackedOnlySource("ai_content_report_email_copied")
    }

    @Test
    fun `GIVEN an ended session WHEN logging in THEN opens the login that notifies its result`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            fill()
            send()
            fail(AiContentReportFailure.SessionEnded)

            // When
            viewModel.onEvent(ReportAiContentUiEvent.OnLoginClick)

            // Then
            assertEquals(
                expected = listOf<NavigationCommand>(
                    NavigationCommand.Navigate(LoginNavRoute(notifyResultViaSnackbar = true)),
                ),
                actual = commands,
            )
        }

    @Test
    fun `GIVEN an ended session WHEN logging in THEN leaves the form ready with everything typed`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            fill()
            send()
            fail(AiContentReportFailure.SessionEnded)

            // When
            viewModel.onEvent(ReportAiContentUiEvent.OnLoginClick)

            // Then
            assertState(filledState)
            assertTrue(viewModel.uiState.value.canSend)
        }

    @Test
    fun `GIVEN an ended session WHEN logging in THEN tracks only the place`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        fill()
        send()
        fail(AiContentReportFailure.SessionEnded)
        tracked.clear()

        // When
        viewModel.onEvent(ReportAiContentUiEvent.OnLoginClick)

        // Then
        assertTrackedOnlySource("ai_content_report_login_clicked")
    }

    @Test
    fun `GIVEN the open form WHEN dismissing THEN closes only this screen`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(ReportAiContentUiEvent.OnDismiss)

        // Then
        assertEquals(
            expected = listOf<NavigationCommand>(NavigationCommand.NavigateBackFrom(route)),
            actual = commands,
        )
    }

    @Test
    fun `GIVEN the open form WHEN dismissing THEN tracks only the place`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(ReportAiContentUiEvent.OnDismiss)

        // Then
        assertTrackedOnlySource("ai_content_report_dismissed")
    }

    @Test
    fun `GIVEN every way out used WHEN the report is sent at last THEN no event holds the texts`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            fill()
            send()
            fail(AiContentReportFailure.SessionEnded)
            viewModel.onEvent(ReportAiContentUiEvent.OnLoginClick)
            viewModel.onEvent(ReportAiContentUiEvent.OnWriteToSupportClick)
            viewModel.onEvent(ReportAiContentUiEvent.OnCopyAddressClick)
            viewModel.onEvent(ReportAiContentUiEvent.OnDismiss)
            send()

            // When
            answer(AiContentReportResult.Sent)

            // Then
            val everythingTracked = tracked.toString()
            assertContains(everythingTracked, "ai_content_report_sent")
            assertFalse(CONTENT in everythingTracked)
            assertFalse(COMMENT in everythingTracked)
        }

    private fun chooseReason(reason: AiContentReportReason) {
        viewModel.onEvent(ReportAiContentUiEvent.OnReasonClick(reason))
    }

    private fun type(text: String) {
        viewModel.onEvent(ReportAiContentUiEvent.OnCommentChanged(text))
    }

    private fun fill() {
        chooseReason(AiContentReportReason.WRONG)
        type(COMMENT)
    }

    private fun send() {
        viewModel.onEvent(ReportAiContentUiEvent.OnSendClick)
    }

    private fun answer(result: AiContentReportResult) {
        answers.trySend(result)
    }

    private fun fail(failure: AiContentReportFailure) {
        answer(AiContentReportResult.Failed(failure))
    }

    private fun assertState(expected: ReportAiContentUiState) {
        assertEquals(
            expected = expected,
            actual = viewModel.uiState.value,
        )
    }

    private fun assertTrackedFailure(reason: String) {
        assertEquals(
            expected = listOf<Pair<String, Map<String, Any>>>(
                "ai_content_report_failed" to mapOf(
                    "source" to "day_study",
                    "reason" to reason,
                ),
            ),
            actual = tracked,
        )
    }

    private fun assertTrackedOnlySource(name: String) {
        assertEquals(
            expected = listOf<Pair<String, Map<String, Any>>>(name to mapOf("source" to "day_study")),
            actual = tracked,
        )
    }

    @Test
    fun `GIVEN a report on its way WHEN the screen closes THEN it is still confirmed`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        viewModel.onEvent(ReportAiContentUiEvent.OnReasonClick(AiContentReportReason.WRONG))
        viewModel.onEvent(ReportAiContentUiEvent.OnSendClick)
        viewModel.onEvent(ReportAiContentUiEvent.OnDismiss)
        viewModel.viewModelScope.cancel()

        // When
        answers.send(AiContentReportResult.Sent)

        // Then
        assertEquals(
            expected = 1,
            actual = messages.size,
        )
        assertContains(
            iterable = tracked.map { (name) -> name },
            element = "ai_content_report_sent",
        )
    }

    private fun TestScope.prepareScenario(route: ReportAiContentNavRoute = this@ReportAiContentViewModelTest.route) {
        val navigator = Navigator()
        val appSnackbarController = AppSnackbarController()
        viewModel = viewModelStore.create(ReportAiContentViewModel::class) {
            ReportAiContentViewModel(
                sendReport = { report ->
                    sentReports += report
                    answers.receive()
                },
                loadReference = { reference -> reference ?: NO_READING },
                mailtoFactory = ReportMailtoFactory(
                    loadTexts = { state ->
                        ReportEmailTexts(
                            subject = "Subject",
                            placeLabel = "Where",
                            place = state.reference.orEmpty(),
                            reasonLabel = "Reason",
                            reason = state.selectedReason?.name,
                            commentLabel = "Comment",
                            contentLabel = "Text",
                        )
                    },
                    encodeMailtoComponent = { it },
                ),
                appSnackbarController = appSnackbarController,
                applicationScope = ApplicationScope(CoroutineScope(testDispatcher)),
                navigator = navigator,
                route = route,
                trackEvent = { name, params -> tracked += name to params },
            )
        }
        backgroundScope.launch { navigator.commands.collect(commands::add) }
        backgroundScope.launch { appSnackbarController.messages.collect(messages::add) }
        backgroundScope.launch { viewModel.uiAction.collect(actions::add) }
    }

    private companion object {
        const val CONTENT = "What the AI wrote about the creation"
        const val COMMENT = "It names the wrong day"
        const val NO_READING = "no reading"
    }
}
