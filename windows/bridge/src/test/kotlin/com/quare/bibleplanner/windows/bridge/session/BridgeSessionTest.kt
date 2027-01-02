package com.quare.bibleplanner.windows.bridge.session

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import com.quare.bibleplanner.windows.bridge.protocol.BridgeMessage
import com.quare.bibleplanner.windows.bridge.protocol.BridgeRequest
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertIs

internal class BridgeSessionTest {
    private val firstState = JsonPrimitive("first")
    private val secondState = JsonPrimitive("second")
    private val event = JsonPrimitive("event")
    private val action = JsonPrimitive("action")
    private val openedRoutes = mutableListOf<Int?>()
    private val createdScreens = mutableListOf<FakeBridgeScreen>()
    private val otherScreens = mutableListOf<FakeBridgeScreen>()
    private val foregroundChanges = mutableListOf<Boolean>()
    private var returnCount = 0
    private val appFailures = mutableListOf<BridgeRequest.AppFailure>()
    private val messages = mutableListOf<BridgeMessage>()
    private lateinit var session: BridgeSession

    @Test
    fun `GIVEN an opened screen WHEN its state changes THEN every change is emitted with its id`() {
        // Given
        prepareScenario()
        openScreen(id = 7)

        // When
        createdScreens.single().changeState(firstState)
        createdScreens.single().changeState(secondState)

        // Then
        assertEquals(
            listOf<BridgeMessage>(
                BridgeMessage.State(
                    id = 7,
                    state = firstState,
                ),
                BridgeMessage.State(
                    id = 7,
                    state = secondState,
                ),
            ),
            messages,
        )
    }

    @Test
    fun `GIVEN two kinds of screen WHEN opening one THEN only the one with that name is built`() {
        // Given
        prepareScenario()

        // When
        openScreen(
            id = 1,
            name = OTHER_SCREEN,
        )

        // Then
        assertEquals(1, otherScreens.size)
        assertEquals(0, createdScreens.size)
        assertEquals(emptyList(), messages)
    }

    @Test
    fun `GIVEN two screens of the same name WHEN both change THEN each state carries the id of its screen`() {
        // Given
        prepareScenario()
        openScreen(id = 1)
        openScreen(id = 2)

        // When
        createdScreens[1].changeState(secondState)
        createdScreens[0].changeState(firstState)

        // Then
        assertEquals(
            listOf<BridgeMessage>(
                BridgeMessage.State(
                    id = 2,
                    state = secondState,
                ),
                BridgeMessage.State(
                    id = 1,
                    state = firstState,
                ),
            ),
            messages,
        )
    }

    @Test
    fun `GIVEN two screens of the same name WHEN sending to one THEN the other gets nothing`() {
        // Given
        prepareScenario()
        openScreen(id = 1)
        openScreen(id = 2)

        // When
        sendEvent(id = 2)

        // Then
        assertEquals(emptyList(), createdScreens[0].events)
        assertEquals(listOf<JsonElement>(event), createdScreens[1].events)
        assertEquals(emptyList(), messages)
    }

    @Test
    fun `GIVEN two open screens WHEN closing one THEN only that one is closed`() {
        // Given
        prepareScenario()
        openScreen(id = 1)
        openScreen(id = 2)

        // When
        session.handle(BridgeRequest.Close(id = 1))

        // Then
        assertEquals(1, createdScreens[0].closeCount)
        assertEquals(0, createdScreens[1].closeCount)
        assertEquals(emptyList(), messages)
    }

    @Test
    fun `GIVEN a closed screen WHEN opening its id again THEN a new screen is built and gets the events`() {
        // Given
        prepareScenario()
        openScreen(id = 1)
        session.handle(BridgeRequest.Close(id = 1))

        // When
        openScreen(id = 1)
        sendEvent(id = 1)

        // Then
        assertEquals(2, createdScreens.size)
        assertEquals(emptyList(), createdScreens[0].events)
        assertEquals(listOf<JsonElement>(event), createdScreens[1].events)
        assertEquals(emptyList(), messages)
    }

    @Test
    fun `GIVEN a session WHEN the person comes back to the window THEN the return is reported`() {
        // Given
        prepareScenario()

        // When
        session.handle(BridgeRequest.Returned)

        // Then
        assertEquals(1, returnCount)
        assertEquals(emptyList(), messages)
    }

    @Test
    fun `GIVEN a session WHEN the app leaves and returns to the foreground THEN both changes are reported`() {
        // Given
        prepareScenario()

        // When
        session.handle(BridgeRequest.Foreground(isForeground = false))
        session.handle(BridgeRequest.Foreground(isForeground = true))

        // Then
        assertEquals(
            listOf(
                false,
                true,
            ),
            foregroundChanges,
        )
        assertEquals(emptyList(), messages)
    }

    @Test
    fun `GIVEN open and closed screens WHEN closing all THEN every open one is closed once`() {
        // Given
        prepareScenario()
        openScreen(id = 1)
        openScreen(id = 2)
        openScreen(
            id = 3,
            name = OTHER_SCREEN,
        )
        session.handle(BridgeRequest.Close(id = 1))

        // When
        session.closeAll()

        // Then
        assertEquals(
            listOf(
                1,
                1,
                1,
            ),
            (createdScreens + otherScreens).map(FakeBridgeScreen::closeCount),
        )
    }

    @Test
    fun `GIVEN all screens closed WHEN sending to one of them THEN emits a failure`() {
        // Given
        prepareScenario()
        openScreen(id = 1)
        session.closeAll()

        // When
        sendEvent(id = 1)

        // Then
        assertEquals(1, getSingleFailure().id)
        assertEquals(emptyList(), createdScreens.single().events)
    }

    @Test
    fun `GIVEN an unknown screen name WHEN opening it THEN emits a failure with its id that names it`() {
        // Given
        prepareScenario()

        // When
        openScreen(
            id = 4,
            name = "missing",
        )

        // Then
        val failure = getSingleFailure()
        assertEquals(4, failure.id)
        assertContains(failure.message, "missing")
    }

    @Test
    fun `GIVEN an unknown screen was refused WHEN opening a known one with that id THEN it opens`() {
        // Given
        prepareScenario()
        openScreen(
            id = 4,
            name = "missing",
        )
        messages.clear()

        // When
        openScreen(id = 4)

        // Then
        assertEquals(1, createdScreens.size)
        assertEquals(emptyList(), messages)
    }

    @Test
    fun `GIVEN an id already open WHEN opening it again THEN emits a failure and builds no screen`() {
        // Given
        prepareScenario()
        openScreen(id = 1)

        // When
        openScreen(
            id = 1,
            name = OTHER_SCREEN,
        )

        // Then
        val failure = getSingleFailure()
        assertEquals(1, failure.id)
        assertContains(failure.message, "1")
        assertEquals(0, otherScreens.size)
    }

    @Test
    fun `GIVEN a refused second open WHEN sending to that id THEN the first screen still gets the event`() {
        // Given
        prepareScenario()
        openScreen(id = 1)
        openScreen(id = 1)

        // When
        sendEvent(id = 1)

        // Then
        assertEquals(0, createdScreens.first().closeCount)
        assertEquals(listOf<JsonElement>(event), createdScreens.first().events)
    }

    @Test
    fun `GIVEN an id that is not open WHEN sending to it THEN emits a failure and other screens get nothing`() {
        // Given
        prepareScenario()
        openScreen(id = 1)

        // When
        sendEvent(id = 9)

        // Then
        val failure = getSingleFailure()
        assertEquals(9, failure.id)
        assertContains(failure.message, "9")
        assertEquals(emptyList(), createdScreens.single().events)
    }

    @Test
    fun `GIVEN an id that is not open WHEN closing it THEN emits a failure and other screens stay open`() {
        // Given
        prepareScenario()
        openScreen(id = 1)

        // When
        session.handle(BridgeRequest.Close(id = 9))

        // Then
        val failure = getSingleFailure()
        assertEquals(9, failure.id)
        assertContains(failure.message, "9")
        assertEquals(0, createdScreens.single().closeCount)
    }

    @Test
    fun `GIVEN a screen that throws on an event WHEN sending to it THEN emits a failure with its id and message`() {
        // Given
        prepareScenario(sendError = IllegalStateException("boom"))
        openScreen(id = 1)

        // When
        sendEvent(id = 1)

        // Then
        assertEquals(
            listOf<BridgeMessage>(
                BridgeMessage.Failure(
                    id = 1,
                    message = "boom",
                ),
            ),
            messages,
        )
    }

    @Test
    fun `GIVEN a screen that threw on an event WHEN using the screens THEN they all still work`() {
        // Given
        prepareScenario(sendError = IllegalStateException("boom"))
        openScreen(id = 1)
        openScreen(
            id = 2,
            name = OTHER_SCREEN,
        )
        sendEvent(id = 1)
        messages.clear()

        // When
        sendEvent(id = 2)
        createdScreens.single().changeState(firstState)

        // Then
        assertEquals(listOf<JsonElement>(event), otherScreens.single().events)
        assertEquals(
            listOf<BridgeMessage>(
                BridgeMessage.State(
                    id = 1,
                    state = firstState,
                ),
            ),
            messages,
        )
    }

    @Test
    fun `GIVEN an error without a message WHEN a screen throws it THEN the failure names the error`() {
        // Given
        prepareScenario(sendError = IllegalStateException())
        openScreen(id = 1)

        // When
        sendEvent(id = 1)

        // Then
        assertContains(getSingleFailure().message, "IllegalStateException")
    }

    @Test
    fun `GIVEN a screen that throws WHEN sending it an event THEN the error is logged for the crash reports`() {
        // Given
        val error = IllegalStateException("boom")
        prepareScenario(sendError = error)
        openScreen(id = 1)

        // When
        val loggedErrors = recordLoggedErrors { sendEvent(id = 1) }

        // Then
        assertEquals(listOf<Throwable?>(error), loggedErrors)
    }

    @Test
    fun `GIVEN a screen that is not open WHEN sending it an event THEN it fails without a crash report`() {
        // Given
        prepareScenario()

        // When
        val loggedErrors = recordLoggedErrors { sendEvent(id = 1) }

        // Then
        assertEquals(emptyList(), loggedErrors)
        assertEquals("The screen 1 is not open", getSingleFailure().message)
    }

    private fun recordLoggedErrors(action: () -> Unit): List<Throwable?> {
        val loggedErrors = mutableListOf<Throwable?>()
        val originalLogWriters = Logger.config.logWriterList
        Logger.setLogWriters(
            object : LogWriter() {
                override fun log(
                    severity: Severity,
                    message: String,
                    tag: String,
                    throwable: Throwable?,
                ) {
                    if (severity == Severity.Error) loggedErrors += throwable
                }
            },
        )
        try {
            action()
        } finally {
            Logger.setLogWriters(originalLogWriters)
        }
        return loggedErrors
    }

    @Test
    fun `GIVEN a foreground change that throws WHEN handling it THEN emits a failure without an id`() {
        // Given
        prepareScenario(foregroundError = IllegalStateException("boom"))

        // When
        session.handle(BridgeRequest.Foreground(isForeground = true))

        // Then
        assertEquals(
            listOf<BridgeMessage>(
                BridgeMessage.Failure(
                    id = null,
                    message = "boom",
                ),
            ),
            messages,
        )
    }

    @Test
    fun `GIVEN an open screen WHEN a later state fails THEN emits a failure with its id and it stays open`() {
        // Given
        prepareScenario()
        openScreen(id = 3)

        // When
        createdScreens.single().failState(IllegalStateException("boom"))
        createdScreens.single().changeState(firstState)

        // Then
        assertEquals(
            listOf(
                BridgeMessage.Failure(
                    id = 3,
                    message = "boom",
                ),
                BridgeMessage.State(
                    id = 3,
                    state = firstState,
                ),
            ),
            messages,
        )
    }

    @Test
    fun `GIVEN a screen that fails to open WHEN opening its id again THEN the id is free and the first is closed`() {
        // Given
        prepareScenario(observeError = IllegalStateException("boom"))
        openScreen(id = 1)

        // When
        openScreen(
            id = 1,
            name = OTHER_SCREEN,
        )

        // Then
        assertEquals("boom", getSingleFailure().message)
        assertEquals(1, createdScreens.single().closeCount)
        assertEquals(1, otherScreens.size)
    }

    @Test
    fun `GIVEN a screen that throws while closing WHEN closing it THEN fails and frees its id`() {
        // Given
        prepareScenario(closeError = IllegalStateException("boom"))
        openScreen(id = 1)

        // When
        session.handle(BridgeRequest.Close(id = 1))
        openScreen(
            id = 1,
            name = OTHER_SCREEN,
        )

        // Then
        assertEquals("boom", getSingleFailure().message)
        assertEquals(1, otherScreens.size)
    }

    @Test
    fun `GIVEN a screen that throws while closing WHEN closing all THEN closes the others too`() {
        // Given
        prepareScenario(closeError = IllegalStateException("boom"))
        openScreen(id = 1)
        openScreen(
            id = 2,
            name = OTHER_SCREEN,
        )

        // When
        session.closeAll()

        // Then
        assertEquals(1, otherScreens.single().closeCount)
    }

    @Test
    fun `GIVEN a session WHEN opening a screen of a route and one of none THEN each is built with its route`() {
        // Given
        prepareScenario()

        // When
        openScreen(
            id = 1,
            route = 5,
        )
        openScreen(
            id = 2,
            route = null,
        )

        // Then
        assertEquals(listOf(5, null), openedRoutes)
        assertEquals(emptyList(), messages)
    }

    @Test
    fun `GIVEN a route the factory refuses WHEN opening its screen THEN emits a failure and the id stays free`() {
        // Given
        prepareScenario(createError = IllegalArgumentException("boom"))

        // When
        openScreen(
            id = 1,
            route = 5,
        )
        openScreen(
            id = 1,
            name = OTHER_SCREEN,
        )

        // Then
        assertEquals(
            BridgeMessage.Failure(
                id = 1,
                message = "boom",
            ),
            getSingleFailure(),
        )
        assertEquals(1, otherScreens.size)
    }

    @Test
    fun `GIVEN two screens WHEN one acts THEN the action is emitted with the id of that screen`() {
        // Given
        prepareScenario()
        openScreen(id = 1)
        openScreen(id = 2)

        // When
        createdScreens[1].act(action)

        // Then
        assertEquals(
            listOf<BridgeMessage>(
                BridgeMessage.Action(
                    id = 2,
                    action = action,
                ),
            ),
            messages,
        )
    }

    @Test
    fun `GIVEN a screen that acts while it opens WHEN opening it THEN the action is emitted with its id`() {
        // Given
        prepareScenario(openingAction = action)

        // When
        openScreen(id = 6)

        // Then
        assertEquals(
            listOf<BridgeMessage>(
                BridgeMessage.Action(
                    id = 6,
                    action = action,
                ),
            ),
            messages,
        )
    }

    @Test
    fun `GIVEN a session WHEN the app reports a failure THEN it is handed over and nothing is emitted`() {
        // Given
        prepareScenario()
        val failure = BridgeRequest.AppFailure(
            name = "System.InvalidOperationException",
            message = "boom",
            frames = emptyList(),
        )

        // When
        session.handle(failure)

        // Then
        assertEquals(listOf(failure), appFailures)
        assertEquals(emptyList(), messages)
    }

    private fun openScreen(
        id: Int,
        name: String = SCREEN,
        route: Int? = null,
    ) {
        session.handle(
            BridgeRequest.Open(
                id = id,
                screen = name,
                route = route,
            ),
        )
    }

    private fun sendEvent(id: Int) {
        session.handle(
            BridgeRequest.Send(
                id = id,
                event = event,
            ),
        )
    }

    private fun getSingleFailure(): BridgeMessage.Failure = assertIs<BridgeMessage.Failure>(messages.single())

    private fun prepareScenario(
        createError: Throwable? = null,
        openingAction: JsonElement? = null,
        observeError: Throwable? = null,
        sendError: Throwable? = null,
        closeError: Throwable? = null,
        foregroundError: Throwable? = null,
    ) {
        session = BridgeSession(
            closingSaves = ClosingSaves(CoroutineScope(Job())),
            screenFactories = mapOf(
                SCREEN to { route ->
                    createError?.let { error -> throw error }
                    openedRoutes += route
                    FakeBridgeScreen(
                        openingAction = openingAction,
                        observeError = observeError,
                        sendError = sendError,
                        closeError = closeError,
                    ).also(createdScreens::add)
                },
                OTHER_SCREEN to {
                    FakeBridgeScreen(
                        openingAction = null,
                        observeError = null,
                        sendError = null,
                        closeError = null,
                    ).also(otherScreens::add)
                },
            ),
            onForegroundChange = { isForeground ->
                foregroundError?.let { error -> throw error }
                foregroundChanges += isForeground
            },
            onReturn = { returnCount++ },
            onAppFailure = appFailures::add,
            emit = messages::add,
        )
    }

    private companion object {
        const val SCREEN = "readingPlan"
        const val OTHER_SCREEN = "other"
    }
}

private class FakeBridgeScreen(
    private val openingAction: JsonElement?,
    private val observeError: Throwable?,
    private val sendError: Throwable?,
    private val closeError: Throwable?,
) : BridgeScreen {
    val events = mutableListOf<JsonElement>()
    var closeCount = 0
        private set
    private var onChange: (JsonElement) -> Unit = {}
    private var onError: (Throwable) -> Unit = {}
    private var onAction: (JsonElement) -> Unit = {}

    fun changeState(state: JsonElement) {
        onChange(state)
    }

    fun failState(error: Throwable) {
        onError(error)
    }

    override fun observeState(
        onChange: (JsonElement) -> Unit,
        onError: (Throwable) -> Unit,
    ) {
        observeError?.let { error -> throw error }
        // Why: a ViewModel may start working, and act, as soon as something watches its state
        openingAction?.let(onAction)
        this.onChange = onChange
        this.onError = onError
    }

    override fun observeActions(onAction: (JsonElement) -> Unit) {
        this.onAction = onAction
    }

    fun act(action: JsonElement) {
        onAction(action)
    }

    override fun send(event: JsonElement) {
        sendError?.let { error -> throw error }
        events += event
    }

    override fun close() {
        closeCount++
        closeError?.let { error -> throw error }
    }
}
