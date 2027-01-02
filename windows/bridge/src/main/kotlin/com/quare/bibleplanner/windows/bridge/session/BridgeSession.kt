package com.quare.bibleplanner.windows.bridge.session

import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import com.quare.bibleplanner.windows.bridge.protocol.BridgeMessage
import com.quare.bibleplanner.windows.bridge.protocol.BridgeRequest
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen

// Why: called on the main thread only, as the ViewModels expect, so the screens need no lock.
internal class BridgeSession(
    private val screenFactories: Map<String, (route: Int?) -> BridgeScreen>,
    private val closingSaves: ClosingSaves,
    private val onForegroundChange: (Boolean) -> Unit,
    private val onReturn: () -> Unit,
    private val onAppFailure: (BridgeRequest.AppFailure) -> Unit,
    private val emit: (BridgeMessage) -> Unit,
) {
    private val screens = mutableMapOf<Int, BridgeScreen>()

    // Why: one bad request answers a failure and the app goes on, instead of taking every screen down with it.
    fun handle(request: BridgeRequest) {
        try {
            execute(request)
        } catch (exception: Exception) {
            emitFailure(
                id = request.getScreenIdOrNull(),
                error = exception,
            )
        }
    }

    fun closeAll() {
        screens.values.forEach { screen ->
            runCatching { closingSaves.track(screen::close) }.onFailure { error ->
                Logger.w(error) { "A screen failed to close" }
            }
        }
        screens.clear()
    }

    private fun execute(request: BridgeRequest) {
        when (request) {
            is BridgeRequest.Open -> open(request)

            is BridgeRequest.Send -> requireScreen(request.id).send(request.event)

            is BridgeRequest.Close -> {
                val screen = requireScreen(request.id)
                screens.remove(request.id)
                closingSaves.track(screen::close)
            }

            is BridgeRequest.Foreground -> onForegroundChange(request.isForeground)

            BridgeRequest.Returned -> onReturn()

            is BridgeRequest.AppFailure -> onAppFailure(request)
        }
    }

    private fun open(request: BridgeRequest.Open) {
        require(request.id !in screens) { "The screen ${request.id} is already open" }
        val createScreen = requireNotNull(screenFactories[request.screen]) { "There is no screen ${request.screen}" }
        val screen = createScreen(request.route)
        screens[request.id] = screen
        runCatching {
            screen.observeActions { action ->
                emit(
                    BridgeMessage.Action(
                        id = request.id,
                        action = action,
                    ),
                )
            }
            screen.observeState(
                onChange = { state ->
                    emit(
                        BridgeMessage.State(
                            id = request.id,
                            state = state,
                        ),
                    )
                },
                onError = { error ->
                    emitFailure(
                        id = request.id,
                        error = error,
                    )
                },
            )
        }.onFailure { error ->
            // Why: the app takes the failure for a screen that never opened, so its id has to be free again.
            screens.remove(request.id)
            closingSaves.track(screen::close)
            throw error
        }
    }

    private fun emitFailure(
        id: Int?,
        error: Throwable,
    ) {
        // Why: only its text crosses to the app, so this is where its stack gets to the crash reports, as an error does.
        val severity = if (error is ScreenNotOpenException) Severity.Warn else Severity.Error
        Logger.log(
            severity = severity,
            tag = Logger.tag,
            throwable = error,
            message = "The screen ${id ?: "of no id"} failed",
        )
        emit(
            BridgeMessage.Failure(
                id = id,
                message = error.message ?: error.toString(),
            ),
        )
    }

    private fun requireScreen(id: Int): BridgeScreen = screens[id] ?: throw ScreenNotOpenException(id)

    private fun BridgeRequest.getScreenIdOrNull(): Int? = when (this) {
        is BridgeRequest.Open -> id
        is BridgeRequest.Send -> id
        is BridgeRequest.Close -> id
        is BridgeRequest.Foreground, BridgeRequest.Returned, is BridgeRequest.AppFailure -> null
    }
}
