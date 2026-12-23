import WatchShared
import WidgetKit

/// Leaves the widgets what to draw, whenever the plan or the account changes.
@MainActor
enum WatchGlancePublisher {
    private static var watch: (any Watch)?

    static func start() {
        MarkReadingIntent.markAsRead = markAsRead
        watch = try? WatchGlances.shared.createChangesWatcher().observe { _ in
            Task { await publish() }
        }
    }

    static func publish() async {
        guard let days = try? await WatchGlances.shared.loadDays() else { return }
        publish(days)
    }

    /// The system draws the widget again as soon as this returns, so what it draws has to be written by then. The
    /// app may be suspended right after, so the sync is left to a background refresh.
    private static func markAsRead(_ reading: WatchGlance.Reading) async {
        let days = try? await WatchGlances.shared.loadDaysAfterMarking(
            weekNumber: Int32(reading.weekNumber),
            dayNumber: Int32(reading.dayNumber),
            readingPlanType: reading.planType
        )
        if let days { publish(days) }
        await WatchBackgroundSync.scheduleNext()
    }

    private static func publish(_ days: [WatchGlanceDay]) {
        guard WatchGlanceStore.write(days.map(WatchGlance.init)) else { return }
        WidgetCenter.shared.reloadAllTimelines()
    }
}
