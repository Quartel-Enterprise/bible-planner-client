package com.quare.bibleplanner.core.watch.presentation.connect

import com.quare.bibleplanner.core.sync.domain.model.SyncOnceResult
import com.quare.bibleplanner.core.user.domain.model.SettledSession
import com.quare.bibleplanner.core.watch.domain.model.OpenOnPhoneResult
import com.quare.bibleplanner.core.watch.domain.model.PhoneApprovalResult
import com.quare.bibleplanner.core.watch.domain.model.PhoneDestination
import com.quare.bibleplanner.core.watch.domain.model.WatchAccountState
import com.quare.bibleplanner.core.watch.fake.FakeWatchAccountRepository
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkConnectionResult
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkModel
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkStartResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class WatchConnectPresenterTest {
    private val linkLife = 10.minutes
    private val longWait = 1.hours
    private val lateApprovalLimit = 6.seconds
    private val dismissedEvent: Pair<String, Map<String, Any>> = "watch_link_dismissed" to emptyMap()

    private lateinit var userId: MutableStateFlow<String?>
    private lateinit var accountRepository: FakeWatchAccountRepository
    private lateinit var screenScope: CoroutineScope
    private lateinit var presenter: WatchConnectPresenter
    private lateinit var states: MutableList<WatchConnectUiState>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var codesSentToPhone: MutableList<String>
    private lateinit var openedDestinations: MutableList<PhoneDestination>
    private var startedLinks = 0
    private var cancelledWaits = 0
    private var downloads = 0

    @Test
    fun `GIVEN a session still being restored WHEN opening the app THEN shows it loading`() = runTest {
        // Given
        prepareScenario(isSessionSettled = false)

        // When
        runCurrent()

        // Then
        assertEquals(WatchConnectUiState.Loading, presenter.uiState.value)
    }

    @Test
    fun `GIVEN a watch nobody connected WHEN opening the app THEN welcomes the person`() = runTest {
        // Given
        prepareScenario()

        // When
        runCurrent()

        // Then
        assertEquals(WatchConnectUiState.Welcome, presenter.uiState.value)
    }

    @Test
    fun `GIVEN a session that ended WHEN opening the app THEN says it ended`() = runTest {
        // Given
        prepareScenario(accountState = WatchAccountState.ENDED)

        // When
        runCurrent()

        // Then
        assertEquals(WatchConnectUiState.SessionEnded, presenter.uiState.value)
    }

    @Test
    fun `GIVEN someone signed in WHEN opening the app THEN goes to the reading`() = runTest {
        // Given
        prepareScenario(
            accountState = WatchAccountState.CONNECTED,
            signedInUserId = USER_ID,
        )

        // When
        runCurrent()

        // Then
        assertEquals(WatchConnectUiState.SignedIn, presenter.uiState.value)
    }

    @Test
    fun `GIVEN another account signed in WHEN the data of the previous one is still being erased THEN waits for it`() =
        runTest {
            // Given
            prepareScenario(
                accountState = WatchAccountState.INTERRUPTED,
                signedInUserId = USER_ID,
            )
            runCurrent()
            val stateWhileErasing = presenter.uiState.value

            // When
            accountRepository.setState(WatchAccountState.CONNECTED)
            runCurrent()

            // Then
            assertEquals(WatchConnectUiState.Loading, stateWhileErasing)
            assertEquals(WatchConnectUiState.SignedIn, presenter.uiState.value)
        }

    @Test
    fun `GIVEN a connected watch offline with a session to renew WHEN opening the app THEN goes to the reading`() =
        runTest {
            // Given
            // An expired session that can't be renewed offline is neither signed in nor signed out.
            prepareScenario(
                accountState = WatchAccountState.CONNECTED,
                isSessionSettled = false,
            )

            // When
            advanceTimeBy(longWait)

            // Then
            assertEquals(WatchConnectUiState.SignedIn, presenter.uiState.value)
        }

    @Test
    fun `GIVEN a session that ended with the app closed WHEN the data is erased THEN says it ended only then`() =
        runTest {
            // Given
            prepareScenario(accountState = WatchAccountState.CONNECTED)
            runCurrent()

            // When
            accountRepository.setState(WatchAccountState.ENDED)
            runCurrent()

            // Then
            assertEquals(listOf(WatchConnectUiState.Loading, WatchConnectUiState.SessionEnded), states)
        }

    @Test
    fun `GIVEN someone signed in WHEN the session ends with the app open THEN says it ended`() = runTest {
        // Given
        prepareScenario(
            accountState = WatchAccountState.CONNECTED,
            signedInUserId = USER_ID,
        )
        runCurrent()

        // When
        userId.value = null
        runCurrent()
        accountRepository.setState(WatchAccountState.ENDED)
        runCurrent()

        // Then
        assertEquals(WatchConnectUiState.SessionEnded, presenter.uiState.value)
        assertFalse(WatchConnectUiState.Welcome in states)
    }

    @Test
    fun `GIVEN a phone that has not answered yet WHEN connecting THEN sends it the code and waits`() = runTest {
        // Given
        prepareScenario(
            phoneAnswer = { awaitCancellation() },
            connection = ::waitForApproval,
        )

        // When
        presenter.onEvent(WatchConnectUiEvent.OnConnectClick)
        runCurrent()

        // Then
        assertEquals(WatchConnectUiState.Connecting, presenter.uiState.value)
        assertEquals(listOf(FIRST_CODE), codesSentToPhone)
        assertEquals(listOf(startedEvent(PAIRED_PHONE_METHOD)), trackedEvents)
    }

    @Test
    fun `GIVEN a phone that approves WHEN connecting THEN downloads the plan and goes to the reading`() = runTest {
        // Given
        prepareScenario(download = ::downloadInTwoSeconds)
        runCurrent()

        // When
        presenter.onEvent(WatchConnectUiEvent.OnConnectClick)
        advanceTimeBy(3.seconds)

        // Then
        assertEquals(
            listOf(
                WatchConnectUiState.Welcome,
                WatchConnectUiState.Connecting,
                WatchConnectUiState.DownloadingPlan,
                WatchConnectUiState.SignedIn,
            ),
            states.withoutLoading(),
        )
        assertEquals(1, downloads)
        assertEquals(
            listOf(
                startedEvent(PAIRED_PHONE_METHOD),
                finishedEvent(
                    method = PAIRED_PHONE_METHOD,
                    result = "connected",
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN an account known a moment after the sign-in WHEN connecting THEN never shows the start again`() =
        runTest {
            // Given
            prepareScenario(
                connection = {
                    backgroundScope.launch {
                        delay(2.seconds)
                        connectAccount()
                    }
                    WatchLinkConnectionResult.CONNECTED
                },
            )
            runCurrent()

            // When
            presenter.onEvent(WatchConnectUiEvent.OnConnectClick)
            advanceTimeBy(3.seconds)

            // Then
            assertEquals(
                listOf(
                    WatchConnectUiState.Welcome,
                    WatchConnectUiState.Connecting,
                    WatchConnectUiState.DownloadingPlan,
                    WatchConnectUiState.SignedIn,
                ),
                states.withoutLoading(),
            )
            assertEquals(1, downloads)
        }

    @Test
    fun `GIVEN a slow first download WHEN it takes over 20 seconds THEN goes to the reading without it`() = runTest {
        // Given
        prepareScenario(download = { awaitCancellation() })
        presenter.onEvent(WatchConnectUiEvent.OnConnectClick)
        advanceTimeBy(19.seconds)
        val stateWhileWaiting = presenter.uiState.value

        // When
        advanceTimeBy(2.seconds)

        // Then
        assertEquals(WatchConnectUiState.DownloadingPlan, stateWhileWaiting)
        assertEquals(WatchConnectUiState.SignedIn, presenter.uiState.value)
    }

    @Test
    fun `GIVEN a first download that fails WHEN connecting THEN goes to the reading anyway`() = runTest {
        // Given
        prepareScenario(download = { SyncOnceResult.FAILED })

        // When
        presenter.onEvent(WatchConnectUiEvent.OnConnectClick)
        runCurrent()

        // Then
        assertEquals(WatchConnectUiState.SignedIn, presenter.uiState.value)
    }

    @Test
    fun `GIVEN a session that ended WHEN connecting again THEN the end is not shown anymore`() = runTest {
        // Given
        prepareScenario(
            accountState = WatchAccountState.ENDED,
            download = ::downloadInTwoSeconds,
        )
        runCurrent()

        // When
        presenter.onEvent(WatchConnectUiEvent.OnConnectClick)
        advanceTimeBy(3.seconds)

        // Then
        assertEquals(
            listOf(
                WatchConnectUiState.SessionEnded,
                WatchConnectUiState.Connecting,
                WatchConnectUiState.DownloadingPlan,
                WatchConnectUiState.SignedIn,
            ),
            states.withoutLoading(),
        )
    }

    @Test
    fun `GIVEN a watch that just connected WHEN its session ends THEN says it ended`() = runTest {
        // Given
        prepareScenario()
        presenter.onEvent(WatchConnectUiEvent.OnConnectClick)
        runCurrent()
        accountRepository.setState(WatchAccountState.CONNECTED)

        // When
        userId.value = null
        accountRepository.setState(WatchAccountState.ENDED)
        runCurrent()

        // Then
        assertEquals(WatchConnectUiState.SessionEnded, presenter.uiState.value)
    }

    @Test
    fun `GIVEN a phone that cannot approve WHEN connecting THEN shows and tracks each reason`() = runTest {
        // Given
        val reasons = listOf(
            PhoneApprovalResult.PHONE_SIGNED_OUT,
            PhoneApprovalResult.PHONE_OUT_OF_REACH,
            PhoneApprovalResult.APP_MISSING,
            PhoneApprovalResult.ACCOUNT_WITHOUT_EMAIL,
            PhoneApprovalResult.FAILED,
        )
        val remainingReasons = reasons.iterator()
        prepareScenario(
            startResults = reasons.map { WatchLinkStartResult.Started(link(FIRST_CODE)) },
            phoneAnswer = { remainingReasons.next() },
            connection = ::waitForApproval,
        )

        // When
        val shownStates = reasons.map {
            presenter.onEvent(WatchConnectUiEvent.OnConnectClick)
            advanceTimeBy(lateApprovalLimit)
            presenter.uiState.value
        }

        // Then
        assertEquals(
            listOf(
                WatchConnectUiState.PhoneSignedOut(isOpenedOnPhone = false),
                WatchConnectUiState.PhoneOutOfReach,
                WatchConnectUiState.PhoneAppMissing(isOpenedOnPhone = false),
                WatchConnectUiState.AccountWithoutEmail,
                WatchConnectUiState.Failed,
            ),
            shownStates,
        )
        assertEquals(
            listOf(
                "phone_signed_out",
                "phone_out_of_reach",
                "phone_app_missing",
                "account_without_email",
                "failed",
            ).map { result ->
                finishedEvent(
                    method = PAIRED_PHONE_METHOD,
                    result = result,
                )
            },
            trackedEvents.filter { (name, _) -> name == FINISHED_EVENT },
        )
    }

    @Test
    fun `GIVEN a code the phone approved WHEN it turns into no session THEN says it failed`() = runTest {
        // Given
        val results = listOf(WatchLinkConnectionResult.EXPIRED, WatchLinkConnectionResult.FAILED)
        val remainingResults = results.iterator()
        prepareScenario(
            startResults = results.map { WatchLinkStartResult.Started(link(FIRST_CODE)) },
            connection = { remainingResults.next() },
        )

        // When
        val shownStates = results.map {
            presenter.onEvent(WatchConnectUiEvent.OnConnectClick)
            runCurrent()
            presenter.uiState.value
        }

        // Then
        assertEquals(listOf<WatchConnectUiState>(WatchConnectUiState.Failed, WatchConnectUiState.Failed), shownStates)
        assertEquals(0, downloads)
    }

    @Test
    fun `GIVEN no network or a server that fails WHEN connecting THEN says which and does not ask the phone`() =
        runTest {
            // Given
            val startResults = listOf(WatchLinkStartResult.NoConnection, WatchLinkStartResult.Failed)
            prepareScenario(startResults = startResults)

            // When
            val shownStates = startResults.map {
                presenter.onEvent(WatchConnectUiEvent.OnConnectClick)
                runCurrent()
                presenter.uiState.value
            }

            // Then
            assertEquals(listOf(WatchConnectUiState.NoConnection, WatchConnectUiState.Failed), shownStates)
            assertTrue(codesSentToPhone.isEmpty())
            assertEquals(
                listOf("no_connection", "failed").map { result ->
                    finishedEvent(
                        method = PAIRED_PHONE_METHOD,
                        result = result,
                    )
                },
                trackedEvents.filter { (name, _) -> name == FINISHED_EVENT },
            )
        }

    @Test
    fun `GIVEN a phone out of reach WHEN using a code THEN shows it readable without asking the phone again`() =
        runTest {
            // Given
            prepareScenario(
                startResults = listOf(
                    WatchLinkStartResult.Started(link(FIRST_CODE)),
                    WatchLinkStartResult.Started(link(SECOND_CODE)),
                ),
                phoneAnswer = { PhoneApprovalResult.PHONE_OUT_OF_REACH },
                connection = ::waitForApproval,
            )
            presenter.onEvent(WatchConnectUiEvent.OnConnectClick)
            runCurrent()

            // When
            presenter.onEvent(WatchConnectUiEvent.OnUseCodeClick)
            runCurrent()

            // Then
            assertEquals(
                WatchConnectUiState.Code(
                    code = "R4T 9WX",
                    validMinutes = 10,
                ),
                presenter.uiState.value,
            )
            assertEquals(listOf(FIRST_CODE), codesSentToPhone)
            assertEquals(startedEvent(CODE_METHOD), trackedEvents.last())
        }

    @Test
    fun `GIVEN a watch nobody connected WHEN using a code THEN says it is getting one until it arrives`() = runTest {
        // Given
        prepareScenario(connection = ::waitForApproval)
        runCurrent()

        // When
        presenter.onEvent(WatchConnectUiEvent.OnUseCodeClick)
        runCurrent()

        // Then
        assertEquals(
            listOf(
                WatchConnectUiState.Welcome,
                WatchConnectUiState.GettingCode,
                WatchConnectUiState.Code(
                    code = "K7M 2QD",
                    validMinutes = 10,
                ),
            ),
            states.withoutLoading(),
        )
    }

    @Test
    fun `GIVEN a paired phone attempt that failed WHEN trying again THEN says it is asking the phone`() = runTest {
        // Given
        prepareScenario(startResults = List(2) { WatchLinkStartResult.NoConnection })
        presenter.onEvent(WatchConnectUiEvent.OnConnectClick)
        runCurrent()
        states.clear()

        // When
        presenter.onEvent(WatchConnectUiEvent.OnRetryClick)
        runCurrent()

        // Then
        assertEquals(listOf(WatchConnectUiState.Connecting, WatchConnectUiState.NoConnection), states)
    }

    @Test
    fun `GIVEN a code attempt that failed WHEN trying again THEN says it is getting a code`() = runTest {
        // Given
        prepareScenario(startResults = List(2) { WatchLinkStartResult.NoConnection })
        presenter.onEvent(WatchConnectUiEvent.OnUseCodeClick)
        runCurrent()
        states.clear()

        // When
        presenter.onEvent(WatchConnectUiEvent.OnRetryClick)
        runCurrent()

        // Then
        assertEquals(listOf(WatchConnectUiState.GettingCode, WatchConnectUiState.NoConnection), states)
    }

    @Test
    fun `GIVEN a phone still answering WHEN switching to the code THEN its late answer changes nothing`() = runTest {
        // Given
        val lateAnswer = CompletableDeferred<PhoneApprovalResult>()
        prepareScenario(
            startResults = listOf(
                WatchLinkStartResult.Started(link(FIRST_CODE)),
                WatchLinkStartResult.Started(link(SECOND_CODE)),
            ),
            phoneAnswer = lateAnswer::await,
            connection = ::waitForApproval,
        )
        presenter.onEvent(WatchConnectUiEvent.OnConnectClick)
        runCurrent()

        // When
        presenter.onEvent(WatchConnectUiEvent.OnUseCodeClick)
        runCurrent()
        lateAnswer.complete(PhoneApprovalResult.PHONE_SIGNED_OUT)
        runCurrent()

        // Then
        assertEquals(
            WatchConnectUiState.Code(
                code = "R4T 9WX",
                validMinutes = 10,
            ),
            presenter.uiState.value,
        )
        assertTrue(trackedEvents.none { (name, _) -> name == FINISHED_EVENT })
    }

    @Test
    fun `GIVEN a code on screen WHEN it is typed on another device THEN goes to the reading`() = runTest {
        // Given
        prepareScenario()

        // When
        presenter.onEvent(WatchConnectUiEvent.OnUseCodeClick)
        runCurrent()

        // Then
        assertEquals(WatchConnectUiState.SignedIn, presenter.uiState.value)
        assertEquals(1, downloads)
        assertEquals(
            finishedEvent(
                method = CODE_METHOD,
                result = "connected",
            ),
            trackedEvents.last(),
        )
    }

    @Test
    fun `GIVEN a code nobody types WHEN it expires THEN says so and never asks for a new one by itself`() = runTest {
        // Given
        prepareScenario(connection = ::expireUnused)
        presenter.onEvent(WatchConnectUiEvent.OnUseCodeClick)

        // When
        advanceTimeBy(longWait)

        // Then
        assertEquals(WatchConnectUiState.CodeExpired, presenter.uiState.value)
        assertEquals(1, startedLinks)
        assertEquals(
            listOf(
                startedEvent(CODE_METHOD),
                finishedEvent(
                    method = CODE_METHOD,
                    result = "code_expired",
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN a code on screen WHEN its time passes THEN counts the minutes down to the last one`() = runTest {
        // Given
        prepareScenario(
            startResults = listOf(
                WatchLinkStartResult.Started(
                    link(
                        code = FIRST_CODE,
                        expiresIn = 2.minutes + 59.seconds,
                    ),
                ),
            ),
            connection = ::expireUnused,
        )
        presenter.onEvent(WatchConnectUiEvent.OnUseCodeClick)

        // When
        advanceTimeBy(3.minutes)

        // Then
        assertEquals(
            listOf(3, 2, 1),
            states.filterIsInstance<WatchConnectUiState.Code>().map { state -> state.validMinutes },
        )
    }

    @Test
    fun `GIVEN an expired code WHEN asking for a new one THEN shows the new one`() = runTest {
        // Given
        prepareScenario(
            startResults = listOf(
                WatchLinkStartResult.Started(link(FIRST_CODE)),
                WatchLinkStartResult.Started(link(SECOND_CODE)),
            ),
            connection = ::expireUnused,
        )
        presenter.onEvent(WatchConnectUiEvent.OnUseCodeClick)
        advanceTimeBy(longWait)

        // When
        presenter.onEvent(WatchConnectUiEvent.OnUseCodeClick)
        runCurrent()

        // Then
        assertEquals(
            WatchConnectUiState.Code(
                code = "R4T 9WX",
                validMinutes = 10,
            ),
            presenter.uiState.value,
        )
        assertEquals(2, startedLinks)
    }

    @Test
    fun `GIVEN a paired phone attempt that failed WHEN trying again THEN asks the phone again`() = runTest {
        // Given
        prepareScenario(
            startResults = listOf(
                WatchLinkStartResult.NoConnection,
                WatchLinkStartResult.Started(link(SECOND_CODE)),
            ),
        )
        presenter.onEvent(WatchConnectUiEvent.OnConnectClick)
        runCurrent()

        // When
        presenter.onEvent(WatchConnectUiEvent.OnRetryClick)
        runCurrent()

        // Then
        assertEquals(listOf(SECOND_CODE), codesSentToPhone)
        assertEquals(WatchConnectUiState.SignedIn, presenter.uiState.value)
    }

    @Test
    fun `GIVEN a code attempt that failed WHEN trying again THEN shows a code and leaves the phone alone`() = runTest {
        // Given
        prepareScenario(
            startResults = listOf(
                WatchLinkStartResult.NoConnection,
                WatchLinkStartResult.Started(link(SECOND_CODE)),
            ),
            connection = ::waitForApproval,
        )
        presenter.onEvent(WatchConnectUiEvent.OnUseCodeClick)
        runCurrent()

        // When
        presenter.onEvent(WatchConnectUiEvent.OnRetryClick)
        runCurrent()

        // Then
        assertEquals(
            WatchConnectUiState.Code(
                code = "R4T 9WX",
                validMinutes = 10,
            ),
            presenter.uiState.value,
        )
        assertTrue(codesSentToPhone.isEmpty())
        assertEquals(startedEvent(CODE_METHOD), trackedEvents.last())
    }

    @Test
    fun `GIVEN a signed out phone WHEN opening its sign-in THEN says what came of it`() = runTest {
        // Given
        val answers = listOf(
            OpenOnPhoneResult.OPENED,
            OpenOnPhoneResult.PHONE_OUT_OF_REACH,
            OpenOnPhoneResult.APP_MISSING,
            OpenOnPhoneResult.FAILED,
        )
        val remainingAnswers = answers.iterator()
        prepareScenario(openOnPhoneAnswer = { remainingAnswers.next() })

        // When
        val shownStates = answers.map {
            presenter.onEvent(WatchConnectUiEvent.OnLogInOnPhoneClick)
            runCurrent()
            presenter.uiState.value
        }

        // Then
        assertEquals(
            listOf(
                WatchConnectUiState.PhoneSignedOut(isOpenedOnPhone = true),
                WatchConnectUiState.PhoneOutOfReach,
                WatchConnectUiState.PhoneAppMissing(isOpenedOnPhone = false),
                WatchConnectUiState.Failed,
            ),
            shownStates,
        )
        assertEquals(answers.map { PhoneDestination.LOGIN }, openedDestinations)
        assertEquals(answers.map { openEvent("login") }, trackedEvents)
    }

    @Test
    fun `GIVEN someone who signed in on the phone WHEN trying again THEN connects through it`() = runTest {
        // Given
        val remainingAnswers = listOf(PhoneApprovalResult.PHONE_SIGNED_OUT, PhoneApprovalResult.APPROVED).iterator()
        prepareScenario(
            startResults = listOf(
                WatchLinkStartResult.Started(link(FIRST_CODE)),
                WatchLinkStartResult.Started(link(SECOND_CODE)),
            ),
            phoneAnswer = { remainingAnswers.next() },
            connection = { if (codesSentToPhone.size == 1) signIn() else waitForApproval() },
        )
        presenter.onEvent(WatchConnectUiEvent.OnConnectClick)
        runCurrent()
        presenter.onEvent(WatchConnectUiEvent.OnLogInOnPhoneClick)
        runCurrent()

        // When
        presenter.onEvent(WatchConnectUiEvent.OnRetryClick)
        runCurrent()

        // Then
        assertEquals(listOf(FIRST_CODE, SECOND_CODE), codesSentToPhone)
        assertEquals(WatchConnectUiState.SignedIn, presenter.uiState.value)
    }

    @Test
    fun `GIVEN a phone without the app WHEN opening its store page THEN says what came of it`() = runTest {
        // Given
        val answers = listOf(
            OpenOnPhoneResult.OPENED,
            OpenOnPhoneResult.PHONE_OUT_OF_REACH,
            OpenOnPhoneResult.APP_MISSING,
            OpenOnPhoneResult.FAILED,
        )
        val remainingAnswers = answers.iterator()
        prepareScenario(openOnPhoneAnswer = { remainingAnswers.next() })

        // When
        val shownStates = answers.map {
            presenter.onEvent(WatchConnectUiEvent.OnInstallOnPhoneClick)
            runCurrent()
            presenter.uiState.value
        }

        // Then
        assertEquals(
            listOf(
                WatchConnectUiState.PhoneAppMissing(isOpenedOnPhone = true),
                WatchConnectUiState.PhoneOutOfReach,
                WatchConnectUiState.Failed,
                WatchConnectUiState.Failed,
            ),
            shownStates,
        )
        assertEquals(answers.map { PhoneDestination.STORE }, openedDestinations)
        assertEquals(answers.map { openEvent("store") }, trackedEvents)
    }

    @Test
    fun `GIVEN a code on screen WHEN going back THEN stops waiting for it and returns to the start`() = runTest {
        // Given
        prepareScenario(connection = ::waitForApproval)
        presenter.onEvent(WatchConnectUiEvent.OnUseCodeClick)
        runCurrent()

        // When
        presenter.onEvent(WatchConnectUiEvent.OnBack)
        runCurrent()

        // Then
        assertEquals(1, cancelledWaits)
        assertEquals(WatchConnectUiState.Welcome, presenter.uiState.value)
        assertEquals(listOf(startedEvent(CODE_METHOD), dismissedEvent), trackedEvents)
    }

    @Test
    fun `GIVEN a session that ended and an attempt that failed WHEN going back THEN still says it ended`() = runTest {
        // Given
        prepareScenario(
            accountState = WatchAccountState.ENDED,
            startResults = listOf(WatchLinkStartResult.NoConnection),
        )
        presenter.onEvent(WatchConnectUiEvent.OnConnectClick)
        runCurrent()

        // When
        presenter.onEvent(WatchConnectUiEvent.OnBack)
        runCurrent()

        // Then
        assertEquals(WatchConnectUiState.SessionEnded, presenter.uiState.value)
    }

    @Test
    fun `GIVEN a code on screen WHEN the screen is gone THEN stops waiting for it`() = runTest {
        // Given
        prepareScenario(connection = ::waitForApproval)
        presenter.onEvent(WatchConnectUiEvent.OnUseCodeClick)
        runCurrent()

        // When
        screenScope.cancel()
        runCurrent()

        // Then
        assertEquals(1, cancelledWaits)
    }

    @Test
    fun `GIVEN a phone whose answer got lost WHEN it approved the code THEN connects anyway`() = runTest {
        // Given
        prepareScenario(
            phoneAnswer = { awaitCancellation() },
            connection = {
                delay(2.seconds)
                signIn()
            },
        )

        // When
        presenter.onEvent(WatchConnectUiEvent.OnConnectClick)
        advanceTimeBy(3.seconds)

        // Then
        assertEquals(WatchConnectUiState.SignedIn, presenter.uiState.value)
    }

    @Test
    fun `GIVEN a phone that failed to answer WHEN its approval is found a moment later THEN connects`() = runTest {
        // Given
        prepareScenario(
            phoneAnswer = { PhoneApprovalResult.FAILED },
            connection = {
                delay(3.seconds)
                signIn()
            },
        )

        // When
        presenter.onEvent(WatchConnectUiEvent.OnConnectClick)
        advanceTimeBy(4.seconds)

        // Then
        assertEquals(WatchConnectUiState.SignedIn, presenter.uiState.value)
        assertFalse(WatchConnectUiState.Failed in states)
    }

    @Test
    fun `GIVEN a phone that refuses WHEN connecting THEN stops waiting for the code`() = runTest {
        // Given
        prepareScenario(
            phoneAnswer = { PhoneApprovalResult.PHONE_SIGNED_OUT },
            connection = ::waitForApproval,
        )

        // When
        presenter.onEvent(WatchConnectUiEvent.OnConnectClick)
        runCurrent()

        // Then
        assertEquals(1, cancelledWaits)
    }

    @Test
    fun `GIVEN a session that vanished WHEN opening the app THEN offers to connect`() = runTest {
        // Given
        prepareScenario(accountState = WatchAccountState.INTERRUPTED)

        // When
        runCurrent()

        // Then
        assertEquals(WatchConnectUiState.Welcome, presenter.uiState.value)
    }

    @Test
    fun `GIVEN an end whose data is being erased WHEN opening the app THEN shows it loading`() = runTest {
        // Given
        prepareScenario(accountState = WatchAccountState.ENDING)

        // When
        advanceTimeBy(longWait)

        // Then
        assertEquals(WatchConnectUiState.Loading, presenter.uiState.value)
    }

    private fun List<WatchConnectUiState>.withoutLoading(): List<WatchConnectUiState> =
        filterNot { state -> state == WatchConnectUiState.Loading }

    private fun signIn(): WatchLinkConnectionResult {
        connectAccount()
        return WatchLinkConnectionResult.CONNECTED
    }

    private fun connectAccount() {
        userId.value = USER_ID
        accountRepository.state.value = WatchAccountState.CONNECTED
    }

    private suspend fun waitForApproval(): WatchLinkConnectionResult = try {
        awaitCancellation()
    } finally {
        cancelledWaits++
    }

    private suspend fun expireUnused(): WatchLinkConnectionResult {
        delay(linkLife)
        return WatchLinkConnectionResult.EXPIRED
    }

    private suspend fun downloadInTwoSeconds(): SyncOnceResult {
        delay(2.seconds)
        return SyncOnceResult.COMPLETED
    }

    private fun observeSession(): Flow<SettledSession> = userId.map { id ->
        id?.let(SettledSession::SignedIn) ?: SettledSession.SignedOut
    }

    private fun link(
        code: String,
        expiresIn: Duration = linkLife,
    ): WatchLinkModel = WatchLinkModel(
        code = code,
        pollToken = "token-of-$code",
        expiresIn = expiresIn,
        pollInterval = 3.seconds,
    )

    private fun startedEvent(method: String): Pair<String, Map<String, Any>> =
        "watch_link_started" to mapOf("method" to method)

    private fun finishedEvent(
        method: String,
        result: String,
    ): Pair<String, Map<String, Any>> = FINISHED_EVENT to mapOf(
        "method" to method,
        "result" to result,
    )

    private fun openEvent(destination: String): Pair<String, Map<String, Any>> =
        "open_on_phone_clicked" to mapOf("destination" to destination)

    private fun TestScope.prepareScenario(
        accountState: WatchAccountState = WatchAccountState.NEVER_CONNECTED,
        signedInUserId: String? = null,
        isSessionSettled: Boolean = true,
        startResults: List<WatchLinkStartResult> = listOf(WatchLinkStartResult.Started(link(FIRST_CODE))),
        phoneAnswer: suspend () -> PhoneApprovalResult = { PhoneApprovalResult.APPROVED },
        connection: suspend () -> WatchLinkConnectionResult = { signIn() },
        download: suspend () -> SyncOnceResult = { SyncOnceResult.COMPLETED },
        openOnPhoneAnswer: () -> OpenOnPhoneResult = { OpenOnPhoneResult.OPENED },
    ) {
        startedLinks = 0
        cancelledWaits = 0
        downloads = 0
        userId = MutableStateFlow(signedInUserId)
        accountRepository = FakeWatchAccountRepository(accountState)
        trackedEvents = mutableListOf()
        codesSentToPhone = mutableListOf()
        openedDestinations = mutableListOf()
        screenScope = CoroutineScope(
            backgroundScope.coroutineContext + SupervisorJob(backgroundScope.coroutineContext.job),
        )
        presenter = WatchConnectPresenter(
            coroutineScope = screenScope,
            observeSettledSession = { if (isSessionSettled) observeSession() else MutableSharedFlow() },
            watchAccountRepository = accountRepository,
            startWatchLink = { startResults[startedLinks++] },
            requestPhoneApproval = { code ->
                codesSentToPhone += code
                phoneAnswer()
            },
            awaitWatchLinkConnection = { connection() },
            refreshWatchData = {
                downloads++
                download()
            },
            openOnPhone = { destination ->
                openedDestinations += destination
                openOnPhoneAnswer()
            },
            trackEvent = { name, params -> trackedEvents += name to params },
        )
        states = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { presenter.uiState.collect(states::add) }
    }

    private companion object {
        const val USER_ID = "user-1"
        const val FIRST_CODE = "K7M2QD"
        const val SECOND_CODE = "R4T9WX"
        const val PAIRED_PHONE_METHOD = "paired_phone"
        const val CODE_METHOD = "code"
        const val FINISHED_EVENT = "watch_link_finished"
    }
}
