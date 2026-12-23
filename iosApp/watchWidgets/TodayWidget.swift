import SwiftUI
import WidgetKit

/// Today's reading, in the Smart Stack and on the watch face.
struct TodayWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "Today", provider: TodayProvider()) { entry in
            TodayWidgetView(glance: entry.glance)
                .containerBackground(for: .widget) { Color(white: 0.11) }
        }
        .configurationDisplayName(Text("widget_name"))
        .description(Text("widget_description"))
        .supportedFamilies([.accessoryRectangular, .accessoryCircular, .accessoryCorner, .accessoryInline])
    }
}

private struct TodayEntry: TimelineEntry {
    let date: Date
    let glance: WatchGlance

    /// The reading still to do is what is worth bringing up in the Smart Stack.
    var relevance: TimelineEntryRelevance? {
        TimelineEntryRelevance(score: glance.reading == nil ? 0 : 1)
    }
}

private struct TodayProvider: TimelineProvider {
    func placeholder(in context: Context) -> TodayEntry {
        TodayEntry(date: .now, glance: .sample)
    }

    func getSnapshot(in context: Context, completion: @escaping (TodayEntry) -> Void) {
        completion(context.isPreview ? TodayEntry(date: .now, glance: .sample) : createEntries()[0])
    }

    /// The app asks for new timelines when something changes, so the last day left just stays.
    func getTimeline(in context: Context, completion: @escaping (Timeline<TodayEntry>) -> Void) {
        completion(Timeline(entries: createEntries(), policy: .never))
    }

    /// Never empty: the day under way comes first, or the last one left, when the app hasn't run for longer than that.
    private func createEntries() -> [TodayEntry] {
        let now = Date.now
        let entries = WatchGlanceStore.read().compactMap { glance in
            startOfDay(of: glance.date).map { TodayEntry(date: $0, glance: glance) }
        }
        let current = entries.last { $0.date <= now }?.glance ?? entries.first?.glance ?? .notConnected
        return [TodayEntry(date: now, glance: current)] + entries.filter { $0.date > now }
    }

    private func startOfDay(of isoDate: String) -> Date? {
        let parts = isoDate.split(separator: "-").compactMap { Int($0) }
        guard parts.count == 3 else { return nil }
        let calendar = Calendar(identifier: .gregorian)
        return calendar.date(from: DateComponents(year: parts[0], month: parts[1], day: parts[2]))
    }
}

private extension WatchGlance {
    /// Before the app is first opened, when it has left nothing.
    static var notConnected: WatchGlance {
        let title = String(localized: "connect_account")
        let note = String(localized: "connect_account_note")
        return WatchGlance(
            date: "",
            isConnected: false,
            kicker: "BIBLE PLANNER",
            headline: title,
            detail: note,
            badge: nil,
            streakDays: nil,
            streakLabel: nil,
            faceTitle: title,
            faceDetail: note,
            dayText: nil,
            planProgress: 0,
            reading: nil,
            markAsReadLabel: ""
        )
    }

    /// What the gallery of widgets shows. It names no book, since the names' translations are in the app.
    static var sample: WatchGlance {
        let title = String(localized: "widget_name")
        return WatchGlance(
            date: "",
            isConnected: true,
            kicker: "BIBLE PLANNER",
            headline: title,
            detail: "87 / 365",
            badge: nil,
            streakDays: 7,
            streakLabel: nil,
            faceTitle: title,
            faceDetail: "87 / 365",
            dayText: "87",
            planProgress: 87.0 / 365,
            reading: nil,
            markAsReadLabel: ""
        )
    }
}
