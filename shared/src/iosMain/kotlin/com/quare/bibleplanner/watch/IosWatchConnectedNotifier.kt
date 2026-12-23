package com.quare.bibleplanner.watch

import com.quare.bibleplanner.core.watchlink.domain.WatchConnectedNotifier
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNUserNotificationCenter

// Why: connecting asks for no notification permission, so without it the watch alone says it is connected.
internal class IosWatchConnectedNotifier : WatchConnectedNotifier {
    private val center = UNUserNotificationCenter.currentNotificationCenter()

    override fun notify(watchName: String) {
        val content = UNMutableNotificationContent().apply {
            setTitle(WatchConnectedText.readTitle(watchName))
            setBody(WatchConnectedText.readMessage())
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
