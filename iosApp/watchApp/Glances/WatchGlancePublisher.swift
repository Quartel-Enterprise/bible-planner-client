import WatchShared
import WidgetKit

/// Leaves the widgets what to draw, whenever the plan or the account changes.
@MainActor
enum WatchGlancePublisher {
    private static var watch: (any Watch)?
    private static var lastPublish: Task<Void, Never>?

    static func start() {
        MarkReadingIntent.markAsRead = markAsRead
        watch = try? WatchGlances.shared.createChangesWatcher().observe { _ in
            Task { await publish() }
        }
    }

    /// For a reload the system put off. With the app on screen it takes nothing from the widgets' daily budget.
    static func redraw() {
        WidgetCenter.shared.reloadAllTimelines()
    }

    static func publish() async {
        await publish { try await WatchGlances.shared.loadDays() }
    }

    /// The system draws the widget again as soon as this returns, so what it draws has to be written by then. The
    /// app may be suspended right after, so the sync is left to a background refresh.
    private static func markAsRead(_ reading: WatchGlance.Reading) async {
        await publish {
            try await WatchGlances.shared.loadDaysAfterMarking(
                weekNumber: Int32(reading.weekNumber),
                dayNumber: Int32(reading.dayNumber),
                readingPlanType: reading.planType
            )
        }
        WatchBackgroundSync.scheduleNext()
    }

    /// One after the other: a load that began before a mark would otherwise end after it, and draw the reading as unread.
    private static func publish(_ loadDays: @escaping () async throws -> [WatchGlanceDay]) async {
        let previousPublish = lastPublish
        let publish = Task {
            await previousPublish?.value
            guard let days = try? await loadDays(), WatchGlanceStore.write(days.map(WatchGlance.init)) else { return }
            WidgetCenter.shared.reloadAllTimelines()
        }
        lastPublish = publish
        await publish.value
    }
}
