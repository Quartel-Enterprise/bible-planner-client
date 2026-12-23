package com.quare.bibleplanner.watch

import bibleplanner.shared.generated.strings.BundledStrings

object WatchConnectedText {
    fun readTitle(watchName: String): String = BundledStrings.notification_watch_connected_title.read(watchName)

    fun readMessage(): String = BundledStrings.notification_watch_connected_message.read()
}
