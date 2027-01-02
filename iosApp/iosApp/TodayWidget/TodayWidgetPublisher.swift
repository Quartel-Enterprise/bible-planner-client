import Foundation
import Shared
import WidgetKit

/// Leaves the widget what to draw, whenever the reading, the plan, the language or the theme changes.
@MainActor
enum TodayWidgetPublisher {
    private static var watch: (any Watch)?
    /// Two taps can mark at once: following starts over only once the last of them is done.
    private static var marksUnderWay = 0

    static func start() {
        MarkTodayReadIntent.markAsRead = markAsRead
        follow()
    }

    private static func follow() {
        watch?.cancel()
        watch = try? TodayWidgets.shared.createWatcher().observe { widget in
            MainActor.assumeIsolated { publish(widget) }
        }
    }

    /// Returns whether the link is one of the widget's.
    static func open(_ url: URL) -> Bool {
        guard url.host == TodayGlance.urlHost else { return false }
        let items = URLComponents(url: url, resolvingAgainstBaseURL: false)?.queryItems ?? []
        func value(_ name: String) -> String? { items.first { $0.name == name }?.value }
        func number(_ name: String) -> KotlinInt? { value(name).flatMap { Int32($0) }.map { KotlinInt(int: $0) } }
        TodayWidgets.shared.open(
            stateName: value("state"),
            weekNumber: number("week"),
            dayNumber: number("day"),
            planTypeName: value("plan")
        )
        return true
    }

    /// The system draws the widget again as soon as this returns, so what it draws has to be written by then. Following the
    /// reading starts over, since a value read before the mark could otherwise arrive after it and draw the day as unread.
    private static func markAsRead(_ reading: TodayGlance.Reading) async {
        marksUnderWay += 1
        watch?.cancel()
        watch = nil
        let widget = try? await TodayWidgets.shared.loadAfterMarking(
            weekNumber: Int32(reading.weekNumber),
            dayNumber: Int32(reading.dayNumber),
            planTypeName: reading.planType
        )
        if let widget { publish(widget) }
        marksUnderWay -= 1
        if marksUnderWay == 0 { follow() }
    }

    private static func publish(_ widget: TodayWidgetModel) {
        guard GlanceStore.write(TodayGlance.glances(of: widget)) else { return }
        WidgetCenter.shared.reloadTimelines(ofKind: TodayGlance.widgetKind)
    }
}
