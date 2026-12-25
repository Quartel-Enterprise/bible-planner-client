package com.quare.bibleplanner.windows.bridge.connection

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.windows.bridge.protocol.BridgeMessage
import com.quare.bibleplanner.windows.bridge.protocol.BridgeRequest
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.IOException
import java.io.Writer
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/*
 * Why: one JSON object per line over the process's own stdin and stdout, which only the app that started it holds, so
 * no other program on the computer can reach the user's data through a port or a pipe with a name.
 */
internal class BridgeConnection(
    private val input: BufferedReader,
    private val output: Writer,
    private val json: Json,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val lastMessagesTimeout: Duration = 500.milliseconds

    // Why: a slow reader on the app's side must never block the main thread the ViewModels run on.
    private val messages = Channel<BridgeMessage>(Channel.UNLIMITED)

    fun emit(message: BridgeMessage) {
        messages.trySend(message)
    }

    // Why: returns when stdin ends, which is also how the process learns that the app was closed or crashed.
    suspend fun run(onRequest: (BridgeRequest) -> Unit) {
        // Why: outside this coroutine, since a write to an app that stopped reading blocks for good and can't be cancelled.
        val writer = CoroutineScope(ioDispatcher).launch { writeMessages() }
        while (true) {
            // Why: .NET writes a byte order mark before the first line when stdin's encoding is Encoding.UTF8.
            val line = withContext(ioDispatcher) { input.readLine() }?.removePrefix(BYTE_ORDER_MARK) ?: break
            if (line.isNotBlank()) decodeOrNull(line)?.let(onRequest)
        }
        messages.close()
        withTimeoutOrNull(lastMessagesTimeout) { writer.join() }
    }

    private suspend fun writeMessages() {
        try {
            for (message in messages) write(message)
        } catch (exception: IOException) {
            // Why: the app closed its end; stdin ends with it, which is what stops the process.
            Logger.w(exception) { "The app stopped reading the bridge" }
            // Why: nobody reads the messages any more, so emit must stop piling them up until stdin ends.
            messages.cancel()
        }
    }

    private fun decodeOrNull(line: String): BridgeRequest? = try {
        json.decodeFromString(BridgeRequest.serializer(), line)
    } catch (exception: SerializationException) {
        emit(
            BridgeMessage.Failure(
                id = null,
                message = exception.message.orEmpty(),
            ),
        )
        null
    }

    // Why: a message that can't be written as JSON answers a failure instead of ending the writer, which would hang the app.
    private fun encode(message: BridgeMessage): String = try {
        json.encodeToString(BridgeMessage.serializer(), message)
    } catch (exception: SerializationException) {
        json.encodeToString(
            BridgeMessage.serializer(),
            BridgeMessage.Failure(
                id = (message as? BridgeMessage.State)?.id,
                message = exception.message.orEmpty(),
            ),
        )
    }

    private fun write(message: BridgeMessage) {
        output.write(encode(message))
        output.write("\n")
        output.flush()
    }

    private companion object {
        const val BYTE_ORDER_MARK = "\uFEFF"
    }
}
