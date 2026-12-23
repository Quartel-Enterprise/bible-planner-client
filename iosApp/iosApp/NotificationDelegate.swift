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
        #if os(iOS)
        // The daily reading reminder has buttons of its own; only iPhone and iPad have it.
        if ReadingReminderResponses.shared.isReadingReminder(response: response) {
            ReadingReminderResponses.shared.handle(response: response, onComplete: completionHandler)
            return
        }
        if WatchConnectedResponses.shared.isWatchConnected(response: response) {
            WatchConnectedResponses.shared.handle()
            completionHandler()
            return
        }
        #endif
        NotificationTapRouter.shared.routeToBibleVersions(notificationId: response.notification.request.identifier)
        completionHandler()
    }
}
