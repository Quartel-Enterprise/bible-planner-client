package com.quare.bibleplanner.core.sync.domain.usecase

import com.quare.bibleplanner.core.sync.domain.model.SyncOnceResult

/*
 * Why: ObserveSync only pulls once realtime connects, which needs the app in the foreground. A process woken for a
 * moment (a watch's Tile, a background refresh) sends what is pending and brings the server's data with this, then
 * ends. It neither opens realtime nor checks the network: whoever schedules it asks for a connection.
 */
fun interface SyncOnce {
    suspend operator fun invoke(): SyncOnceResult
}
