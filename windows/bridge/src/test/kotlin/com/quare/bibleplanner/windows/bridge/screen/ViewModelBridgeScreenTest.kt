package com.quare.bibleplanner.windows.bridge.screen

import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ViewModelBridgeScreenTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val scope = CoroutineScope(dispatcher)
    private val state = MutableStateFlow("first")
    private val changes = mutableListOf<JsonElement>()
    private val errors = mutableListOf<String?>()
    private val events = mutableListOf<JsonElement>()
    private var clearCount = 0
    private lateinit var screen: BridgeScreen

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        screen = ViewModelBridgeScreen(
            stateWatcher = FlowWatcher(
                flow = state,
                scope = scope,
            ),
            encodeState = { value ->
                check(value != BROKEN_STATE) { "broken" }
                JsonPrimitive(value)
            },
            watchActions = { onAction -> onAction(JsonPrimitive("action")) },
            handleEvent = events::add,
            clear = { clearCount++ },
        )
    }

    @AfterTest
    fun tearDown() {
        scope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN a state WHEN observing THEN gets it and every later one`() {
        // Given
        observe()

        // When
        state.value = "second"

        // Then
        assertEquals(listOf<JsonElement>(JsonPrimitive("first"), JsonPrimitive("second")), changes)
        assertEquals(emptyList(), errors)
    }

    @Test
    fun `GIVEN a state that fails to encode WHEN observing THEN reports it and goes on with the next one`() {
        // Given
        observe()

        // When
        state.value = BROKEN_STATE
        state.value = "third"

        // Then
        assertEquals(listOf<String?>("broken"), errors)
        assertEquals(listOf<JsonElement>(JsonPrimitive("first"), JsonPrimitive("third")), changes)
    }

    @Test
    fun `GIVEN a screen WHEN sending an event and closing it THEN hands over both`() {
        // Given
        val event = JsonPrimitive("event")

        // When
        screen.send(event)
        screen.close()

        // Then
        assertEquals(listOf<JsonElement>(event), events)
        assertEquals(1, clearCount)
    }

    @Test
    fun `GIVEN a screen WHEN observing its actions THEN gets the ones it watches`() {
        // Given
        val actions = mutableListOf<JsonElement>()

        // When
        screen.observeActions(actions::add)

        // Then
        assertEquals(listOf<JsonElement>(JsonPrimitive("action")), actions)
        assertEquals(emptyList(), changes)
    }

    private fun observe() {
        screen.observeState(
            onChange = changes::add,
            onError = { error -> errors += error.message },
        )
    }

    private companion object {
        const val BROKEN_STATE = "broken state"
    }
}
