import SwiftUI
import WidgetKit

struct TodayWidgetView: View {
    let glance: WatchGlance

    @Environment(\.widgetFamily) private var family
    /// True in the Smart Stack, false on the watch face, where a button does nothing.
    @Environment(\.showsWidgetContainerBackground) private var isInSmartStack

    var body: some View {
        switch family {
        case .accessoryCircular: circular
        case .accessoryCorner: corner
        case .accessoryInline: inline
        default: if isInSmartStack { SmartStackView(glance: glance) } else { faceLines }
        }
    }

    /// Without an account the small ones show only the app's icon.
    @ViewBuilder private var circular: some View {
        if glance.isConnected {
            Gauge(value: glance.planProgress) {
                EmptyView()
            } currentValueLabel: {
                dayOrDone
            }
            .gaugeStyle(.accessoryCircularCapacity)
            .tint(.watchAccent)
            .accessibilityElement()
            .accessibilityLabel(faceText)
        } else {
            appIcon
        }
    }

    @ViewBuilder private var corner: some View {
        if glance.isConnected {
            dayOrDone
                .font(.title2.bold())
                .widgetLabel {
                    Gauge(value: glance.planProgress) { EmptyView() }
                        .tint(.watchAccent)
                }
                .accessibilityElement()
                .accessibilityLabel(faceText)
        } else {
            appIcon
        }
    }

    private var inline: some View {
        Label(glance.isConnected ? faceText : glance.faceTitle, systemImage: "book.closed.fill")
    }

    private var faceLines: some View {
        VStack(alignment: .leading, spacing: 1) {
            Text(verbatim: "BIBLE PLANNER")
                .font(.caption2.weight(.semibold))
                .foregroundStyle(Color.watchAccent)
                .widgetAccentable()
            Text(glance.faceTitle)
                .font(.headline)
            Text(glance.faceDetail)
                .font(.footnote)
                .foregroundStyle(.secondary)
        }
        .lineLimit(1)
        .minimumScaleFactor(0.8)
        .frame(maxWidth: .infinity, alignment: .leading)
        .accessibilityElement(children: .combine)
    }

    @ViewBuilder private var dayOrDone: some View {
        if let dayText = glance.dayText {
            Text(dayText)
        } else {
            Image(systemName: "checkmark")
                .fontWeight(.bold)
        }
    }

    private var appIcon: some View {
        Image(systemName: "book.closed.fill")
            .font(.title2)
            .widgetAccentable()
            .accessibilityLabel(Text(glance.faceTitle))
    }

    private var faceText: String {
        "\(glance.faceTitle) · \(glance.faceDetail)"
    }
}

private struct SmartStackView: View {
    let glance: WatchGlance

    @Environment(\.colorSchemeContrast) private var contrast

    var body: some View {
        HStack(spacing: 8) {
            lines
            if let reading = glance.reading {
                markAsReadButton(reading)
            }
        }
        .padding(.horizontal, 4)
    }

    private var lines: some View {
        VStack(alignment: .leading, spacing: 1) {
            Text(glance.kicker)
                .font(.caption2.weight(.semibold))
                .foregroundStyle(Color.watchAccent)
                .widgetAccentable()
            Text(glance.headline)
                .font(.headline)
                .lineLimit(2)
            HStack(spacing: 6) {
                Text(glance.detail)
                    .foregroundStyle(.secondary)
                if let badge = glance.badge {
                    Text(badge)
                        .fontWeight(.semibold)
                        .foregroundStyle(.secondary)
                        .padding(.horizontal, 6)
                        .overlay { Capsule().strokeBorder(.tertiary) }
                }
                if let streakDays = glance.streakDays {
                    streak(streakDays)
                }
            }
            .font(.caption2)
        }
        .lineLimit(1)
        .minimumScaleFactor(0.7)
        .frame(maxWidth: .infinity, alignment: .leading)
        .accessibilityElement(children: .combine)
    }

    /// The number alone: the words don't fit next to the button. VoiceOver reads them.
    private func streak(_ days: Int) -> some View {
        HStack(spacing: 2) {
            Image(systemName: "flame.fill")
                .foregroundStyle(Color(red: 1, green: 215 / 255, blue: 0))
            Text(days, format: .number)
                .fontWeight(.semibold)
        }
        .accessibilityElement()
        .accessibilityLabel(glance.streakLabel ?? "\(days)")
    }

    private func markAsReadButton(_ reading: WatchGlance.Reading) -> some View {
        Button(intent: MarkReadingIntent(reading: reading)) {
            Image(systemName: "checkmark")
                .font(.body.bold())
                // The accent color is lighter with the system's increased contrast, too light for white.
                .foregroundStyle(contrast == .increased ? .black : .white)
                .frame(width: 36, height: 36)
                .background(Color.watchAccent, in: .circle)
        }
        .buttonStyle(.plain)
        .accessibilityLabel(glance.markAsReadLabel)
    }
}

private extension Color {
    static let watchAccent = Color("AccentColor")
}
