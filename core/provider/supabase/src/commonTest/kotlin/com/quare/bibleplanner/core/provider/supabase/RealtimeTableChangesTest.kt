package com.quare.bibleplanner.core.provider.supabase

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.realtime
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

internal class RealtimeTableChangesTest {
    private val rejoinDelay = 2.seconds
    private val reconnectDelay = 3.seconds
    private lateinit var server: FakeRealtimeServer
    private lateinit var client: SupabaseClient
    private lateinit var realtime: Realtime
    private lateinit var failures: MutableList<String?>

    @Test
    fun `GIVEN an observed table WHEN observing it again THEN both observers stay subscribed`() = runClientTest {
        // Given
        prepareScenario(isConnectable = true)
        observeRows()
        runCurrent()

        // When
        observeRows()
        runCurrent()

        // Then
        assertEquals(
            expected = emptyList(),
            actual = failures,
        )
        assertEquals(
            expected = List(2) { RealtimeChannel.Status.SUBSCRIBED },
            actual = getChannelStatuses(),
        )
    }

    @Test
    fun `GIVEN two observers of a table WHEN the first stops THEN the second stays subscribed`() = runClientTest {
        // Given
        prepareScenario(isConnectable = true)
        val first = observeRows()
        observeRows()
        runCurrent()

        // When
        first.cancel()
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(RealtimeChannel.Status.SUBSCRIBED),
            actual = getChannelStatuses(),
        )
        assertEquals(
            expected = 1,
            actual = server.leftTopics.size,
        )
    }

    @Test
    fun `GIVEN an observer stopped while connecting WHEN observing after a reconnection THEN only the new one stays`() =
        runClientTest {
            // Given
            prepareScenario(isConnectable = false)
            val stopped = observeRows()
            runCurrent()
            stopped.cancel()
            runCurrent()
            server.connectionGate.complete(Unit)
            realtime.connect()
            server.dropConnection()
            advanceTimeBy(reconnectDelay * 2)

            // When
            observeRows()
            runCurrent()

            // Then
            assertEquals(
                expected = emptyList(),
                actual = failures,
            )
            assertEquals(
                expected = listOf(RealtimeChannel.Status.SUBSCRIBED),
                actual = getChannelStatuses(),
            )
        }

    @Test
    fun `GIVEN an observer stopped after a rejected join WHEN the retry is due THEN joins no channel`() =
        runClientTest {
            // Given
            prepareScenario(isConnectable = true)
            server.isRejectingJoins = true
            val stopped = observeRows()
            runCurrent()
            stopped.cancel()
            runCurrent()
            server.isRejectingJoins = false

            // When
            advanceTimeBy(rejoinDelay * 2)

            // Then
            assertEquals(
                expected = 1,
                actual = server.joinedTopics.size,
            )
            assertEquals(
                expected = emptyList(),
                actual = getChannelStatuses(),
            )
        }

    @Test
    fun `GIVEN a rejected join WHEN all channels are removed before the retry is due THEN joins no channel`() =
        runClientTest {
            // Given
            prepareScenario(isConnectable = true)
            server.isRejectingJoins = true
            val stopped = observeRows()
            runCurrent()

            // When
            realtime.removeAllChannels()
            stopped.cancel()
            server.isRejectingJoins = false
            advanceTimeBy(rejoinDelay * 2)

            // Then
            assertEquals(
                expected = 1,
                actual = server.joinedTopics.size,
            )
            assertEquals(
                expected = emptyList(),
                actual = getChannelStatuses(),
            )
        }

    // Why: the client's heartbeat never ends, and runTest runs what is left on its scheduler until nothing is, so a
    // client still open when the body ends would keep the test running forever.
    private fun runClientTest(body: suspend TestScope.() -> Unit): TestResult = runTest {
        try {
            body()
        } finally {
            client.close()
        }
    }

    private fun getChannelStatuses(): List<RealtimeChannel.Status> = realtime.subscriptions.values
        .map { channel -> channel.status.value }

    private fun TestScope.observeRows(): Job = backgroundScope.launch {
        realtime
            .observeUserRows<PostgresAction>(
                table = "user_devices",
                userId = "user-1",
                userIdColumn = USER_ID_COLUMN,
                upserted = { action -> action },
                deleted = { action -> action },
            ).catch { error -> failures += error.message }
            .collect {}
    }

    @OptIn(SupabaseInternal::class)
    private fun TestScope.prepareScenario(isConnectable: Boolean) {
        failures = mutableListOf()
        server = FakeRealtimeServer()
        if (isConnectable) server.connectionGate.complete(Unit)
        client = createSupabaseClient(
            supabaseUrl = "https://project.supabase.co",
            supabaseKey = "anon-key",
        ) {
            httpEngine = MockEngine { respondOk() }
            coroutineDispatcher = StandardTestDispatcher(testScheduler)
            install(Realtime) {
                websocketFactory = server
                accessToken = { null }
                rejoinDelay = this@RealtimeTableChangesTest.rejoinDelay
                reconnectDelay = this@RealtimeTableChangesTest.reconnectDelay
            }
        }
        realtime = SerializedRemovalRealtime(delegate = client.realtime)
    }
}
