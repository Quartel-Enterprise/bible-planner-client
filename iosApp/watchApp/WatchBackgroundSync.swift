import WatchKit
import WatchShared
import WidgetKit

/// Syncs the watch while the app is off the screen, where nothing else waits for the network: the marks the server
/// hasn't confirmed, and what was read on another device, for the widgets to show it.
///
/// The system decides when each refresh runs, and may never run one for a watch whose face has none of the app's
/// complications. The marks then go up the next time the app opens.
enum WatchBackgroundSync {
    static let identifier = "sync"
    private static let firstDelay: TimeInterval = 60
    private static let retryDelay: TimeInterval = 15 * 60
    /// Only while a widget is in use: without one, nobody sees what the refresh brings.
    private static let widgetDelay: TimeInterval = 60 * 60
    /// The system ends a refresh at 15 seconds.
    private static let timeLimit: TimeInterval = 13

    @MainActor
    static func scheduleNext() async {
        // A sync with the app open may have sent what an earlier run still owed.
        if (try? WatchLifecycle.shared.hasSentEverything()) == true { isSyncOwed = false }
        if (try? WatchLifecycle.shared.isSyncPending()) == true {
            isSyncOwed = true
            schedule(after: firstDelay)
        } else if await hasWidgets() {
            schedule(after: widgetDelay)
        }
    }

    /// Asks for the next refresh before syncing, since the system may suspend the app first. A scheduled refresh can't be
    /// canceled, so without widgets the one left after a sync that completed finds nothing owed and asks for no other.
    static func run() async {
        let start = Date()
        let isOwed = isSyncOwed
        let isInUse = await hasWidgets()
        guard isOwed || isInUse else { return }
        await schedule(after: isOwed ? retryDelay : widgetDelay)
        let hasEnded = try? await WatchLifecycle.shared.syncInBackground().boolValue
        if hasEnded == true { isSyncOwed = false }
        await WatchGlancePublisher.publish()
        // Here too, since the system may suspend the app before its own download ends. Last, with the time left.
        let timeLeft = timeLimit - Date().timeIntervalSince(start)
        if hasEnded == true, timeLeft > 0 {
            try? await WatchLifecycle.shared.downloadUpcomingChapters(timeLimitSeconds: timeLeft)
        }
    }

    private static func hasWidgets() async -> Bool {
        await withCheckedContinuation { continuation in
            WidgetCenter.shared.getCurrentConfigurations { result in
                continuation.resume(returning: (try? result.get())?.isEmpty == false)
            }
        }
    }

    /// Kept on disk: the refresh may start the app again, with no memory of the marks it left behind.
    private static var isSyncOwed: Bool {
        get { UserDefaults.standard.bool(forKey: "isBackgroundSyncOwed") }
        set { UserDefaults.standard.set(newValue, forKey: "isBackgroundSyncOwed") }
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
