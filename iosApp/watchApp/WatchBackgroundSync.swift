import WatchKit
import WatchShared

/// Sends the marks the server hasn't confirmed once the app is off the screen, where nothing else waits for the network.
///
/// The system decides when each refresh runs, and may never run one for a watch whose face has none of the app's
/// complications. The marks then go up the next time the app opens.
enum WatchBackgroundSync {
    static let identifier = "sync"
    private static let firstDelay: TimeInterval = 60
    private static let retryDelay: TimeInterval = 15 * 60

    @MainActor
    static func scheduleIfPending() {
        guard (try? WatchLifecycle.shared.isSyncPending()) == true else { return }
        schedule(after: firstDelay)
    }

    static func run() async {
        let hasEnded = try? await WatchLifecycle.shared.syncInBackground().boolValue
        guard hasEnded != true else { return }
        await schedule(after: retryDelay)
    }

    @MainActor
    private static func schedule(after delay: TimeInterval) {
        WKApplication.shared().scheduleBackgroundRefresh(
            withPreferredDate: Date(timeIntervalSinceNow: delay),
            userInfo: identifier as NSString,
            scheduledCompletion: { _ in }
        )
    }
}
