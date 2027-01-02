import SwiftUI
import WidgetKit

/// Today's reading on the Home Screen and on the Lock Screen of the iPhone and iPad.
struct TodayWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: TodayGlance.widgetKind, provider: TodayProvider()) { entry in
            TodayWidgetView(glance: entry.glance)
                .widgetURL(entry.glance.url)
        }
        .configurationDisplayName(Text("widget_name"))
        .description(Text("widget_description"))
        .supportedFamilies([.systemSmall, .systemMedium, .accessoryRectangular, .accessoryCircular, .accessoryInline])
    }
}

private struct TodayEntry: TimelineEntry {
    let date: Date
    let glance: TodayGlance

    /// The reading still to do is what is worth bringing up in a Smart Stack.
    var relevance: TimelineEntryRelevance? {
        TimelineEntryRelevance(score: glance.reading == nil ? 0 : 1)
    }
}

private struct TodayProvider: TimelineProvider {
    func placeholder(in context: Context) -> TodayEntry {
        TodayEntry(date: .now, glance: .sample)
    }

    /// The gallery shows the person's own reading, once the app has left one.
    func getSnapshot(in context: Context, completion: @escaping (TodayEntry) -> Void) {
        completion(createEntries(beforeFirstOpen: context.isPreview ? .sample : .beforeFirstOpen)[0])
    }

    /// The app asks for a new timeline when something changes, so the last day left just stays.
    func getTimeline(in context: Context, completion: @escaping (Timeline<TodayEntry>) -> Void) {
        completion(Timeline(entries: createEntries(beforeFirstOpen: .beforeFirstOpen), policy: .never))
    }

    private func createEntries(beforeFirstOpen: TodayGlance) -> [TodayEntry] {
        TodayGlance
            .timeline(of: GlanceStore.read(), beforeFirstOpen: beforeFirstOpen)
            .map { TodayEntry(date: $0.date, glance: $0.glance) }
    }
}

private extension TodayGlance {
    /// When the app has left nothing yet.
    static var beforeFirstOpen: TodayGlance {
        createOwn(
            headline: String(localized: "open_app"),
            detail: String(localized: "open_app_note"),
            progress: 0,
            progressText: "",
            dayText: nil
        )
    }

    static var sample: TodayGlance {
        createOwn(
            headline: String(localized: "sample_reading"),
            detail: String(localized: "sample_day"),
            progress: 0.25,
            progressText: String(format: String(localized: "sample_progress")),
            dayText: "91"
        )
    }

    /// With the widget's own text, in the system's language, since the app's tables aren't here.
    private static func createOwn(
        headline: String,
        detail: String,
        progress: Double,
        progressText: String,
        dayText: String?
    ) -> TodayGlance {
        TodayGlance(
            date: "",
            theme: "SYSTEM",
            state: nil,
            kicker: String(localized: "widget_name"),
            kickerSymbol: nil,
            headline: headline,
            detail: detail,
            badge: nil,
            progress: progress,
            progressText: progressText,
            dayText: dayText,
            reading: nil,
            markAsReadLabel: ""
        )
    }
}
