package com.quare.bibleplanner.core.date

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.datetime.TimeZone
import java.util.TimeZone as JavaTimeZone

internal class AndroidObserveSystemTimeZone(
    private val context: Context,
) : ObserveSystemTimeZone {
    override fun invoke(): Flow<TimeZone> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(
                context: Context,
                intent: Intent,
            ) {
                /*
                 * Why: the app's process drops its cached default zone on a message of its own, which nothing
                 * orders before this broadcast. Dropping it here too makes the next read see the new zone.
                 */
                JavaTimeZone.setDefault(null)
                trySend(Unit)
            }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(Intent.ACTION_TIMEZONE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        awaitClose { context.unregisterReceiver(receiver) }
    }.conflate().toSystemTimeZone()
}
