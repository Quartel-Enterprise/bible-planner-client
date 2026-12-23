package com.quare.bibleplanner.core.watchlink.domain

fun interface WatchConnectedNotifier {
    fun notify(watchName: String)
}
