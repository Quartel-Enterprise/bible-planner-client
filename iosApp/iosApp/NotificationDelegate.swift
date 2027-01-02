import UserNotifications
import Shared

class NotificationDelegate: NSObject, UNUserNotificationCenterDelegate {
    static let shared = NotificationDelegate()

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler:
            @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        completionHandler([.banner, .sound])
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        // The daily reading reminder has buttons of its own.
        if ReadingReminderResponses.shared.isReadingReminder(response: response) {
            #if os(macOS)
            if ReadingReminderResponses.shared.isOpeningApp(response: response) { MacAppDelegate.showMainWindow() }
            #endif
            ReadingReminderResponses.shared.handle(response: response, onComplete: completionHandler)
            return
        }
        #if os(iOS)
        if WatchConnectedResponses.shared.isWatchConnected(response: response) {
            WatchConnectedResponses.shared.handle()
            completionHandler()
            return
        }
        #else
        // A download's notification opens the Bible versions, which need the window back if it was closed.
        MacAppDelegate.showMainWindow()
        #endif
        NotificationTapRouter.shared.routeToBibleVersions(notificationId: response.notification.request.identifier)
        completionHandler()
    }
}
