package com.quare.bibleplanner.core.provider.supabase

import com.quare.bibleplanner.core.utils.suspendRunCatching
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.realtime.RealtimeChannel
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/*
 * Why: supabase-kt (still in 3.9.0-beta-1) schedules a deferred disconnect on every removeChannel
 * that leaves no subscriptions, but keeps only the last job, so addChannel can't cancel the others.
 * Concurrent removals, or removals after removeAllChannels, then disconnect live channels later in
 * the foreground and realtime silently stops. The serialized removals can go once supabase-kt#1414 ships:
 * https://github.com/supabase-community/supabase-kt/issues/1414
 *
 * It also only leaves the SUBSCRIBED channels it removes. One whose join was rejected waits to rejoin, and would add
 * itself back once removed, so each channel is unsubscribed first, which cancels the rejoin. That can go once
 * supabase-kt cancels the rejoin of a removed channel itself.
 */
internal class SerializedRemovalRealtime(
    private val delegate: Realtime,
) : Realtime by delegate {
    private val removalMutex = Mutex()

    override suspend fun removeChannel(channel: RealtimeChannel) {
        removalMutex.withLock {
            // Why: a channel already gone (or replaced under its topic) would only schedule another disconnect.
            if (delegate.subscriptions[channel.topic] === channel) {
                leave(channel)
                delegate.removeChannel(channel)
            }
        }
    }

    override suspend fun removeAllChannels() {
        removalMutex.withLock {
            delegate.subscriptions.values
                .toList()
                .forEach { channel -> leave(channel) }
            delegate.removeAllChannels()
        }
    }

    // Why: a leave that can't go out (the socket is down) must not keep the channel, to be rejoined later.
    private suspend fun leave(channel: RealtimeChannel) {
        suspendRunCatching { channel.unsubscribe() }
    }
}
