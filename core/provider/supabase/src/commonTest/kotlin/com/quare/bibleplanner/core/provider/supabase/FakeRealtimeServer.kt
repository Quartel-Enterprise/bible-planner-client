package com.quare.bibleplanner.core.provider.supabase

import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.RealtimeMessage
import io.github.jan.supabase.realtime.RealtimeProtocolVersion
import io.github.jan.supabase.realtime.websocket.RealtimeWebsocket
import io.github.jan.supabase.realtime.websocket.RealtimeWebsocketFactory
import io.ktor.websocket.Frame
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.Channel
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/*
 * Why: the channel lifecycle under test (joins, rejoins, the subscriptions map) is supabase-kt's own, so the tests run
 * its real client and fake only the socket: a server that answers every join, with an error while isRejectingJoins.
 */
@OptIn(SupabaseInternal::class)
internal class FakeRealtimeServer : RealtimeWebsocketFactory {
    val connectionGate = CompletableDeferred<Unit>()
    val joinedTopics = mutableListOf<String>()
    val leftTopics = mutableListOf<String>()
    var isRejectingJoins = false
    private val acceptance = buildJsonObject {
        put("status", "ok")
        putJsonObject("response") { putJsonArray("postgres_changes") {} }
    }
    private val rejection = buildJsonObject { put("status", "error") }
    private var connection: Connection? = null

    override suspend fun create(url: String): RealtimeWebsocket {
        connectionGate.await()
        return Connection().also { connection = it }
    }

    fun dropConnection() {
        connection?.drop()
    }

    private inner class Connection : RealtimeWebsocket {
        private val frames = Channel<Frame>(Channel.UNLIMITED)
        private var lastRef = 0

        override val hasIncomingMessages: Boolean = true

        override fun makeRef(): String = (lastRef++).toString()

        override suspend fun receive(): Frame = frames.receive()

        override suspend fun send(
            message: RealtimeMessage,
            vsn: RealtimeProtocolVersion,
        ) {
            when (message.event) {
                RealtimeChannel.CHANNEL_EVENT_JOIN -> {
                    joinedTopics += message.topic
                    reply(
                        message = message,
                        payload = if (isRejectingJoins) rejection else acceptance,
                    )
                }

                RealtimeChannel.CHANNEL_EVENT_LEAVE -> leftTopics += message.topic
            }
        }

        override suspend fun send(data: ByteArray) {}

        override suspend fun blockUntilDisconnect() {
            awaitCancellation()
        }

        override fun disconnect() {}

        fun drop() {
            frames.close(IllegalStateException("socket closed"))
        }

        private fun reply(
            message: RealtimeMessage,
            payload: JsonObject,
        ) {
            val text = buildJsonArray {
                add(message.joinRef)
                add(message.ref)
                add(message.topic)
                add(RealtimeChannel.CHANNEL_EVENT_REPLY)
                add(payload)
            }.toString()
            frames.trySend(Frame.Text(text))
        }
    }
}
