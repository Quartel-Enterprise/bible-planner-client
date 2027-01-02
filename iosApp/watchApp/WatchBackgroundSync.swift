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
    /// Only while a widget shows someone's reading: without one, nobody sees what the refresh brings.
    private static let widgetDelay: TimeInterval = 60 * 60
    /// The system ends a refresh at 15 seconds, counted from before the app started, which takes some of them: the
    /// same margin the sync leaves itself.
    private static let timeLimit: TimeInterval = 10

    /// The refresh for the marks is asked for before this returns: the app may be suspended soon after it leaves the
    /// screen. Only the widgets' one waits for the system to say whether any is in use.
    @MainActor
    static func scheduleNext() {
        // A sync with the app open may have sent what an earlier run still owed.
        if (try? WatchLifecycle.shared.hasSentEverything()) == true { isSyncOwed = false }
        if (try? WatchLifecycle.shared.isSyncPending()) == true {
            isSyncOwed = true
            schedule(after: firstDelay)
        } else {
            Task {
                if await hasWidgetsToUpdate() { schedule(after: widgetDelay) }
            }
        }
    }

    /// Asks for the next refresh before syncing, since the system may suspend the app first. Without widgets, the one left
    /// after a sync that completed finds nothing owed and asks for no other.
    static func run() async {
        let start = Date()
        let isOwed = isSyncOwed
        let isInUse = await hasWidgetsToUpdate()
        guard isOwed || isInUse else { return }
        await schedule(after: isOwed ? retryDelay : widgetDelay)
        let result = (try? await WatchLifecycle.shared.syncInBackground()) ?? .failed
        if result != .failed { isSyncOwed = false }
        await WatchGlancePublisher.publish()
        // Here too, since the system may suspend the app before its own download ends. Last, with the time left.
        let timeLeft = timeLimit - Date().timeIntervalSince(start)
        if result == .completed, timeLeft > 0 {
            try? await WatchLifecycle.shared.downloadUpcomingChapters(timeLimitSeconds: timeLeft)
        }
    }

    private static func hasWidgetsToUpdate() async -> Bool {
        guard GlanceStore<WatchGlance>.read().contains(where: \.isConnected) else { return false }
        return await withCheckedContinuation { continuation in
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

    /// The system keeps a single refresh waiting: asking for another cancels the one before.
    @MainActor
    private static func schedule(after delay: TimeInterval) {
        WKApplication.shared().scheduleBackgroundRefresh(
            withPreferredDate: Date(timeIntervalSinceNow: delay),
            userInfo: identifier as NSString,
            scheduledCompletion: { _ in }
        )
    }
}
