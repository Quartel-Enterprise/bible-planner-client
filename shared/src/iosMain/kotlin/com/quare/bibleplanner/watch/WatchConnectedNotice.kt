package com.quare.bibleplanner.watch

import bibleplanner.shared.generated.strings.BundledStrings
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNUserNotificationCenter

// Why: connecting asks for no notification permission, so without it the watch alone says it is connected.
internal class WatchConnectedNotice {
    private val center = UNUserNotificationCenter.currentNotificationCenter()

    fun show(watchName: String) {
        val content = UNMutableNotificationContent().apply {
            setTitle(BundledStrings.notification_watch_connected_title.read(watchName))
            setBody(BundledStrings.notification_watch_connected_message.read())
        }
        center.addNotificationRequest(
            request = UNNotificationRequest.requestWithIdentifier(NOTIFICATION_ID, content, trigger = null),
            withCompletionHandler = null,
        )
    }

    companion object {
        const val NOTIFICATION_ID = "watch_connected"
    }
}
