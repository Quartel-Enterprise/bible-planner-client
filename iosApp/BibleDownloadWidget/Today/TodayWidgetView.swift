import AppIntents
import SwiftUI
import WidgetKit

struct TodayWidgetView: View {
    let glance: TodayGlance

    @Environment(\.widgetFamily) private var family
    @Environment(\.colorScheme) private var systemColorScheme
    @Environment(\.widgetRenderingMode) private var renderingMode

    var body: some View {
        content
            .environment(\.colorScheme, colorScheme)
            .containerBackground(for: .widget) {
                Color(.systemBackground).environment(\.colorScheme, colorScheme)
            }
    }

    @ViewBuilder private var content: some View {
        switch family {
        case .accessoryCircular: circular
        case .accessoryRectangular: rectangular
        case .accessoryInline: Label(inlineText, systemImage: "book.closed.fill")
        case .systemSmall: SmallTodayView(glance: glance)
        default: MediumTodayView(glance: glance)
        }
    }

    /// The theme picked in the app wins over the system's, where the widget is drawn in its own colors. The Lock Screen and
    /// a tinted Home Screen turn how light they are into how opaque, so dark text would vanish there.
    private var colorScheme: ColorScheme {
        guard renderingMode == .fullColor else { return systemColorScheme }
        return switch glance.theme {
        case "LIGHT": .light
        case "DARK": .dark
        default: systemColorScheme
        }
    }

    private var circular: some View {
        Gauge(value: glance.progress) {
            EmptyView()
        } currentValueLabel: {
            if let dayText = glance.dayText {
                Text(dayText)
            } else {
                Image(systemName: glance.state == nil ? "book.closed.fill" : "checkmark")
                    .fontWeight(.bold)
            }
        }
        .gaugeStyle(.accessoryCircularCapacity)
        .accessibilityElement()
        .accessibilityLabel(inlineText)
    }

    private var rectangular: some View {
        VStack(alignment: .leading, spacing: 1) {
            Text(glance.kicker)
                .font(.caption.weight(.semibold))
                .widgetAccentable()
            Text(glance.headline)
                .font(.headline)
            Text(glance.detail)
                .font(.caption)
                .foregroundStyle(.secondary)
        }
        .lineLimit(1)
        .minimumScaleFactor(0.8)
        .frame(maxWidth: .infinity, alignment: .leading)
        .accessibilityElement(children: .combine)
    }

    private var inlineText: String {
        glance.detail.isEmpty ? glance.headline : "\(glance.headline) · \(glance.detail)"
    }
}

private struct SmallTodayView: View {
    let glance: TodayGlance

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            TodayKicker(glance: glance, maxLines: 2)
            Text(glance.headline)
                .font(.title3.bold())
                .lineLimit(2)
                .minimumScaleFactor(0.7)
            Spacer(minLength: 0)
            HStack(alignment: .bottom, spacing: 8) {
                TodayDetail(glance: glance, isStacked: true)
                Spacer(minLength: 0)
                if let reading = glance.reading {
                    Button(intent: MarkTodayReadIntent(reading: reading)) {
                        Image(systemName: "checkmark")
                            .font(.body.bold())
                            .foregroundStyle(.white)
                            .frame(width: 40, height: 40)
                            .background(Color.todayAccent, in: .circle)
                    }
                    .buttonStyle(.plain)
                    .widgetAccentable()
                    .accessibilityLabel(glance.markAsReadLabel)
                }
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
    }
}

private struct MediumTodayView: View {
    let glance: TodayGlance

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            TodayKicker(glance: glance, maxLines: 1)
            Text(glance.headline)
                .font(.title2.bold())
                .lineLimit(1)
                .minimumScaleFactor(0.7)
            Spacer(minLength: 0)
            if !glance.progressText.isEmpty {
                ProgressView(value: glance.progress)
                    .tint(.todayAccent)
                    .widgetAccentable()
                    .accessibilityHidden(true)
                Text(glance.progressText)
                    .font(.footnote)
                    .foregroundStyle(.secondary)
            }
            HStack(spacing: 8) {
                TodayDetail(glance: glance, isStacked: false)
                Spacer(minLength: 0)
                if let reading = glance.reading {
                    Button(intent: MarkTodayReadIntent(reading: reading)) {
                        Text(glance.markAsReadLabel)
                            .font(.subheadline.weight(.semibold))
                            .lineLimit(1)
                            .fixedSize()
                            .foregroundStyle(.white)
                            .padding(.horizontal, 16)
                            .frame(height: 36)
                            .background(Color.todayAccent, in: .capsule)
                    }
                    .buttonStyle(.plain)
                    .widgetAccentable()
                }
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
    }
}

private struct TodayKicker: View {
    let glance: TodayGlance
    let maxLines: Int

    var body: some View {
        HStack(alignment: .firstTextBaseline, spacing: 4) {
            if let symbol = glance.kickerSymbol {
                Image(systemName: symbol)
                    .accessibilityHidden(true)
            }
            Text(glance.kicker)
        }
        .font(.footnote.weight(.semibold))
        .foregroundStyle(Color.todayAccent)
        .widgetAccentable()
        .lineLimit(maxLines)
        .minimumScaleFactor(0.8)
    }
}

private struct TodayDetail: View {
    let glance: TodayGlance
    /// The small widget has no room for the badge beside the day.
    let isStacked: Bool

    var body: some View {
        let layout = isStacked ? AnyLayout(VStackLayout(alignment: .leading, spacing: 0)) : AnyLayout(HStackLayout(spacing: 6))
        layout {
            if let badge = glance.badge {
                Text(badge)
                    .fontWeight(.semibold)
                    .foregroundStyle(.orange)
            }
            Text(glance.detail)
                .foregroundStyle(.secondary)
        }
        .font(.footnote)
        .lineLimit(isStacked ? 2 : 1)
        .minimumScaleFactor(0.8)
    }
}

private extension Color {
    /// By name, since a widget's `accentColor` is the system's blue and not the one of the assets.
    static let todayAccent = Color("AccentColor")
}
