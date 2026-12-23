import SwiftUI
import WidgetKit

/// A complication that only opens the app, until the one of the day's reading takes its place.
struct OpenAppWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "OpenApp", provider: OpenAppProvider()) { _ in
            Image(systemName: "book.closed.fill")
                .font(.title2)
                .widgetAccentable()
                .accessibilityLabel(Text(verbatim: "Bible Planner"))
                .containerBackground(for: .widget) { AccessoryWidgetBackground() }
        }
        .configurationDisplayName(Text(verbatim: "Bible Planner"))
        .supportedFamilies([.accessoryCircular, .accessoryCorner])
    }
}

private struct OpenAppEntry: TimelineEntry {
    let date: Date
}

private struct OpenAppProvider: TimelineProvider {
    func placeholder(in context: Context) -> OpenAppEntry {
        OpenAppEntry(date: .now)
    }

    func getSnapshot(in context: Context, completion: @escaping (OpenAppEntry) -> Void) {
        completion(OpenAppEntry(date: .now))
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<OpenAppEntry>) -> Void) {
        completion(Timeline(entries: [OpenAppEntry(date: .now)], policy: .never))
    }
}
