package com.quare.bibleplanner.windows.bridge.connection

import com.quare.bibleplanner.windows.bridge.protocol.BridgeMessage
import com.quare.bibleplanner.windows.bridge.protocol.BridgeRequest
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import java.io.BufferedReader
import java.io.IOException
import java.io.StringReader
import java.io.StringWriter
import java.io.Writer
import java.util.concurrent.CountDownLatch
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTime

internal class BridgeConnectionTest {
    private val json = Json

    // The connection gives up after half a second; the rest is room for a busy machine
    private val giveUpLimit: Duration = 3.seconds
    private val requests = mutableListOf<BridgeRequest>()
    private val output = StringWriter()
    private val writtenLines: List<String>
        get() = output.toString().lines().dropLast(1)
    private val writtenMessages: List<BridgeMessage>
        get() = writtenLines.map { line -> json.decodeFromString(BridgeMessage.serializer(), line) }
    private lateinit var connection: BridgeConnection

    @Test
    fun `GIVEN several requests WHEN running THEN each reaches the callback in order`() = runTest {
        // Given
        prepareScenario(
            input = "{\"type\":\"open\",\"id\":1,\"screen\":\"readingPlan\",\"route\":null}\n" +
                "{\"type\":\"foreground\",\"isForeground\":true}\n" +
                "{\"type\":\"close\",\"id\":1}\n",
        )

        // When
        connection.run(requests::add)

        // Then
        assertEquals(
            listOf(
                BridgeRequest.Open(
                    id = 1,
                    screen = "readingPlan",
                    route = null,
                ),
                BridgeRequest.Foreground(isForeground = true),
                BridgeRequest.Close(id = 1),
            ),
            requests,
        )
        assertEquals("", output.toString())
    }

    @Test
    fun `GIVEN blank lines between requests WHEN running THEN they are ignored without a failure`() = runTest {
        // Given
        prepareScenario(input = "\n   \n{\"type\":\"close\",\"id\":1}\n\t\n\n{\"type\":\"close\",\"id\":2}\n\n")

        // When
        connection.run(requests::add)

        // Then
        assertEquals(
            listOf<BridgeRequest>(
                BridgeRequest.Close(id = 1),
                BridgeRequest.Close(id = 2),
            ),
            requests,
        )
        assertEquals("", output.toString())
    }

    @Test
    fun `GIVEN a byte order mark before the first line WHEN running THEN its request still arrives`() = runTest {
        // Given
        prepareScenario(input = "\uFEFF{\"type\":\"close\",\"id\":1}\n")

        // When
        connection.run(requests::add)

        // Then
        assertEquals(listOf<BridgeRequest>(BridgeRequest.Close(id = 1)), requests)
        assertEquals("", output.toString())
    }

    @Test
    fun `GIVEN lines that are not valid requests WHEN running THEN each answers a failure without an id`() = runTest {
        // Given
        val invalidLines = listOf(
            "not json",
            "{\"type\":\"close\",\"id\":1",
            "{}",
            "[]",
            "5",
            "null",
            "{\"type\":\"unknown\",\"id\":1}",
            "{\"type\":\"open\",\"id\":1}",
            "{\"type\":\"close\",\"id\":\"one\"}",
        )
        prepareScenario(input = invalidLines.joinToString("\n"))

        // When
        connection.run(requests::add)

        // Then
        assertEquals(emptyList(), requests)
        assertEquals(invalidLines.size, writtenMessages.size)
        writtenMessages.forEach { message ->
            assertIs<BridgeMessage.Failure>(message)
            assertNull(message.id)
            assertTrue(message.message.isNotBlank())
        }
    }

    @Test
    fun `GIVEN an invalid line between two requests WHEN running THEN both requests reach the callback`() = runTest {
        // Given
        prepareScenario(input = "{\"type\":\"close\",\"id\":1}\nnot json\n{\"type\":\"close\",\"id\":2}")

        // When
        connection.run(requests::add)

        // Then
        assertEquals(
            listOf<BridgeRequest>(
                BridgeRequest.Close(id = 1),
                BridgeRequest.Close(id = 2),
            ),
            requests,
        )
        assertEquals(1, writtenMessages.size)
    }

    @Test
    fun `GIVEN messages queued before stdin ends WHEN running THEN each is written as one line in order`() = runTest {
        // Given
        prepareScenario(input = "")
        connection.emit(BridgeMessage.Ready)
        connection.emit(
            BridgeMessage.State(
                id = 1,
                state = JsonPrimitive("first"),
            ),
        )
        connection.emit(
            BridgeMessage.State(
                id = 2,
                state = JsonNull,
            ),
        )

        // When
        connection.run(requests::add)

        // Then
        assertEquals(
            "{\"type\":\"ready\"}\n" +
                "{\"type\":\"state\",\"id\":1,\"state\":\"first\"}\n" +
                "{\"type\":\"state\",\"id\":2,\"state\":null}\n",
            output.toString(),
        )
    }

    @Test
    fun `GIVEN a message with line breaks WHEN running THEN it is still written as a single line`() = runTest {
        // Given
        val message = BridgeMessage.Failure(
            id = 1,
            message = "first\nsecond\r\nthird",
        )
        prepareScenario(input = "")
        connection.emit(message)

        // When
        connection.run(requests::add)

        // Then
        assertEquals(1, writtenLines.size)
        assertEquals(listOf<BridgeMessage>(message), writtenMessages)
    }

    @Test
    fun `GIVEN answers emitted by the callback WHEN running THEN they keep the order of the requests`() = runTest {
        // Given
        prepareScenario(input = "{\"type\":\"close\",\"id\":1}\nnot json\n{\"type\":\"close\",\"id\":2}")

        // When
        connection.run { request ->
            val id = assertIs<BridgeRequest.Close>(request).id
            connection.emit(
                BridgeMessage.Failure(
                    id = id,
                    message = "answer",
                ),
            )
        }

        // Then
        assertEquals(
            listOf(
                1,
                null,
                2,
            ),
            writtenMessages.map { message -> assertIs<BridgeMessage.Failure>(message).id },
        )
    }

    @Test
    fun `GIVEN stdin still open WHEN emitting a message THEN it is written without waiting for the end`() =
        runBlocking<Unit> {
            // Given
            val input = OpenInput()
            val liveOutput = LineSignalWriter()
            prepareScenario(
                input = input,
                output = liveOutput,
                ioDispatcher = Dispatchers.IO,
            )
            val running = launch(Dispatchers.Default) { connection.run(requests::add) }

            // When
            connection.emit(BridgeMessage.Ready)
            val wasWrittenWhileOpen = liveOutput.awaitFlush()
            input.end()
            running.join()

            // Then
            assertTrue(wasWrittenWhileOpen)
        }

    @Test
    fun `GIVEN an app that stopped reading WHEN stdin ends THEN run returns within about half a second`() =
        runBlocking<Unit> {
            // Given
            val blockedOutput = BlockedWriter()
            prepareScenario(
                input = BufferedReader(StringReader("{\"type\":\"close\",\"id\":1}")),
                output = blockedOutput,
                ioDispatcher = Dispatchers.IO,
            )
            connection.emit(BridgeMessage.Ready)

            // When
            val elapsed = measureTime { connection.run(requests::add) }
            blockedOutput.release()

            // Then
            assertEquals(listOf<BridgeRequest>(BridgeRequest.Close(id = 1)), requests)
            assertTrue(elapsed < giveUpLimit, "run took $elapsed")
        }

    @Test
    fun `GIVEN an app that closed its end WHEN stdin ends THEN run returns within about half a second`() =
        runBlocking<Unit> {
            // Given
            prepareScenario(
                input = BufferedReader(StringReader("{\"type\":\"close\",\"id\":1}\n{\"type\":\"close\",\"id\":2}")),
                output = ClosedWriter(),
                ioDispatcher = Dispatchers.IO,
            )
            connection.emit(BridgeMessage.Ready)
            connection.emit(BridgeMessage.Ready)

            // When
            val elapsed = measureTime { connection.run(requests::add) }

            // Then
            assertEquals(2, requests.size)
            assertTrue(elapsed < giveUpLimit, "run took $elapsed")
        }

    private fun TestScope.prepareScenario(input: String) {
        prepareScenario(
            input = BufferedReader(StringReader(input)),
            output = output,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )
    }

    private fun prepareScenario(
        input: BufferedReader,
        output: Writer,
        ioDispatcher: CoroutineDispatcher,
    ) {
        connection = BridgeConnection(
            input = input,
            output = output,
            json = json,
            ioDispatcher = ioDispatcher,
        )
    }
}

// Blocks on readLine, as stdin does, until the test ends it
private class OpenInput : BufferedReader(StringReader("")) {
    private val ended = CountDownLatch(1)

    fun end() {
        ended.countDown()
    }

    override fun readLine(): String? {
        ended.await()
        return null
    }
}

private class LineSignalWriter : StringWriter() {
    private val flushes = LinkedBlockingQueue<Unit>()

    fun awaitFlush(): Boolean = flushes.poll(5, TimeUnit.SECONDS) != null

    override fun flush() {
        flushes.add(Unit)
    }
}

// Blocks far longer than the connection may wait, but not for good, so a regression fails instead of hanging the build
private class BlockedWriter : StringWriter() {
    private val released = CountDownLatch(1)

    fun release() {
        released.countDown()
    }

    override fun write(text: String) {
        released.await(10, TimeUnit.SECONDS)
    }
}

private class ClosedWriter : StringWriter() {
    override fun write(text: String): Unit = throw IOException("The pipe has been ended")
}
