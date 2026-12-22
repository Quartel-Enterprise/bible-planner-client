package com.quare.bibleplanner.core.date

import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.datetime.TimeZone
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSSystemTimeZoneDidChangeNotification

internal class AppleObserveSystemTimeZone : ObserveSystemTimeZone {
    override fun invoke(): Flow<TimeZone> = callbackFlow {
        val observer = NSNotificationCenter.defaultCenter.addObserverForName(
            name = NSSystemTimeZoneDidChangeNotification,
            `object` = null,
            queue = NSOperationQueue.mainQueue,
        ) { trySend(Unit) }
        awaitClose { NSNotificationCenter.defaultCenter.removeObserver(observer) }
    }.conflate().toSystemTimeZone()
}
