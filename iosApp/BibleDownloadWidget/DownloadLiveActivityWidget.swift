import ActivityKit
import AppIntents
import SwiftUI
import WidgetKit

// MARK: - Widget Declaration

/// The Live Activity of one kind of download: the same for all, but for how each names what it downloads.
struct DownloadLiveActivityWidget<Attributes: DownloadActivityPresentation>: Widget {
    var body: some WidgetConfiguration {
        ActivityConfiguration(for: Attributes.self) { context in
            LockScreenLiveActivityView(context: context)
        } dynamicIsland: { context in
            DynamicIsland {
                DynamicIslandExpandedRegion(.leading) {
                    Link(destination: context.attributes.destination) {
                        DynamicIslandLeadingView(context: context)
                    }
                }
                DynamicIslandExpandedRegion(.center) {
                    Link(destination: context.attributes.destination) {
                        DynamicIslandCenterView(context: context)
                    }
                }
                DynamicIslandExpandedRegion(.trailing) {
                    DynamicIslandTrailingButtons(context: context)
                }
                DynamicIslandExpandedRegion(.bottom) {
                    if let title = context.attributes.islandTitle {
                        Link(destination: context.attributes.destination) {
                            Text(title)
                                .font(.system(size: 15, weight: .semibold))
                                .foregroundColor(.white)
                                .lineLimit(1)
                                .frame(maxWidth: .infinity, alignment: .leading)
                                .padding(.horizontal, 4)
                        }
                    }
                }
            } compactLeading: {
                CompactLeadingView(context: context)
            } compactTrailing: {
                CompactTrailingView(context: context)
            } minimal: {
                MinimalView(context: context)
            }
        }
    }
}

// MARK: - Shared Constants

/// The accent's dark value: the Live Activity draws on its own dark surface in every appearance.
private let accentOnDarkSurface = Color(hex: "6D88FF")

// MARK: - Extensions

/// The app sends the text in its own language; a state an older build left behind has none and shows English.
private extension DownloadActivityState {
    var stateText: String {
        if let stateLabel { return stateLabel }
        switch downloadState {
        case .downloading: return "Downloading…"
        case .paused:      return "Paused"
        case .complete:    return "Ready!"
        case .failed:      return "Couldn't download"
        }
    }

    var progressText: String {
        progressLabel ?? "\(progressStr)% Complete"
    }

    var percentText: String {
        percentLabel ?? "\(progressStr)%"
    }
}

private extension DownloadActivityAttributes {
    func intent(_ action: DownloadAction) -> DownloadActionIntent {
        DownloadActionIntent(kind: Self.kind, action: action, downloadId: downloadId)
    }
}

// MARK: - What each kind of download shows

/// How a kind of download names what it downloads, and where a tap leads.
protocol DownloadActivityPresentation: DownloadActivityAttributes {
    associatedtype Heading: View
    associatedtype Mark: View

    /// Whether the person can pause it; one the system stopped resumes either way.
    static var canPause: Bool { get }
    var destination: URL { get }
    /// A line of its own in the expanded Dynamic Island, when the download has a title.
    var islandTitle: String? { get }
    /// What downloads, on the Lock Screen.
    func heading(_ state: DownloadActivityState) -> Heading
    /// What downloads, in the little room the Dynamic Island has.
    func mark(size: CGFloat) -> Mark
}

extension BibleDownloadAttributes: DownloadActivityPresentation {
    static var canPause: Bool { true }

    var destination: URL { URL(string: "bibleplanner://navigate/bible-versions")! }

    var islandTitle: String? { nil }

    func heading(_ state: DownloadActivityState) -> some View {
        Text(versionId.uppercased())
            .font(.system(size: 34, weight: .black))
            .foregroundColor(.white)
            .lineLimit(1)
    }

    func mark(size: CGFloat) -> some View {
        Text(versionId.uppercased())
            .font(.system(size: size, weight: .black))
            .foregroundColor(.white)
            .lineLimit(1)
    }
}

extension EpisodeDownloadAttributes: DownloadActivityPresentation {
    static var canPause: Bool { false }

    var destination: URL { URL(string: "bibleplanner://navigate/episode-download/\(downloadId)")! }

    var islandTitle: String? { title }

    func heading(_ state: DownloadActivityState) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            if let title {
                Text(title)
                    .font(.system(size: 20, weight: .bold))
                    .foregroundColor(.white)
                    .lineLimit(2)
            }
            if let name = state.nameLabel {
                Text(name)
                    .font(.system(size: title == nil ? 20 : 15, weight: .semibold))
                    .foregroundColor(.white)
                    .lineLimit(1)
            }
        }
    }

    /// The Episodes tab's symbol.
    func mark(size: CGFloat) -> some View {
        Image(systemName: "play.tv.fill")
            .font(.system(size: size + 1, weight: .bold))
            .foregroundColor(.white)
    }
}

// MARK: - Shared Action Buttons

private struct DownloadActionButtons<Attributes: DownloadActivityPresentation>: View {
    let context: ActivityViewContext<Attributes>
    var buttonSize: CGFloat = 16

    private var spacing: CGFloat { buttonSize < 16 ? 6 : 10 }

    var body: some View {
        HStack(spacing: spacing) {
            if context.state.downloadState == .downloading, Attributes.canPause {
                LiveActivityButton(
                    systemImage: "pause.fill",
                    tint: accentOnDarkSurface,
                    size: buttonSize,
                    intent: context.attributes.intent(.pause)
                )
            } else if context.state.downloadState == .paused {
                LiveActivityButton(
                    systemImage: "play.fill",
                    tint: accentOnDarkSurface,
                    size: buttonSize,
                    intent: context.attributes.intent(.resume)
                )
            }
            LiveActivityButton(
                systemImage: "xmark",
                tint: Color(hex: "FF453A"),
                size: buttonSize,
                intent: context.attributes.intent(.cancel)
            )
        }
    }
}

// MARK: - Lock Screen View

struct LockScreenLiveActivityView<Attributes: DownloadActivityPresentation>: View {
    let context: ActivityViewContext<Attributes>

    var body: some View {
        VStack(spacing: 0) {
            HStack(alignment: .top) {
                VStack(alignment: .leading, spacing: 4) {
                    context.attributes.heading(context.state)
                    Text(context.state.stateText)
                        .font(.system(size: 13, weight: .medium))
                        .foregroundColor(Color(hex: "C6C6D0"))
                        .kerning(0.3)
                }
                Spacer()
                if context.state.downloadState.isUnfinished {
                    DownloadActionButtons(context: context)
                }
            }

            Spacer(minLength: 12)

            VStack(spacing: 8) {
                HStack(alignment: .lastTextBaseline) {
                    Text(context.state.percentText)
                        .font(.system(size: 28, weight: .bold))
                        .foregroundColor(accentOnDarkSurface)
                    Spacer()
                    if let label = context.state.estimatedTimeLabel {
                        Text(label.uppercased())
                            .font(.system(size: 10, weight: .semibold))
                            .foregroundColor(Color(hex: "C6C6D0"))
                            .kerning(1.5)
                    }
                }
                ProgressBarView(progress: context.state.progress)
            }
        }
        .padding(20)
        .background(Color(hex: "1E1F25"))
        .widgetURL(context.attributes.destination)
    }
}

// MARK: - Dynamic Island: Expanded Leading

struct DynamicIslandLeadingView<Attributes: DownloadActivityPresentation>: View {
    let context: ActivityViewContext<Attributes>

    var body: some View {
        ZStack {
            Circle()
                .stroke(Color(hex: "34343A"), lineWidth: 4)
                .frame(width: 44, height: 44)
            Circle()
                .trim(from: 0, to: context.state.progress)
                .stroke(
                    accentOnDarkSurface,
                    style: StrokeStyle(lineWidth: 4, lineCap: .round)
                )
                .frame(width: 44, height: 44)
                .rotationEffect(.degrees(-90))
            context.attributes.mark(size: 9)
        }
        .padding(.leading, 4)
    }
}

// MARK: - Dynamic Island: Expanded Center

struct DynamicIslandCenterView<Attributes: DownloadActivityPresentation>: View {
    let context: ActivityViewContext<Attributes>

    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            if let name = context.state.nameLabel {
                Text(name)
                    .font(.system(size: 13, weight: .semibold))
                    .foregroundColor(.white)
                    .lineLimit(1)
            }
            Text(context.state.progressText)
                .font(.system(size: 13, weight: .bold))
                .foregroundColor(accentOnDarkSurface)
            Text(context.state.stateText.uppercased())
                .font(.system(size: 10, weight: .medium))
                .foregroundColor(Color(hex: "C6C6D0"))
                .kerning(1.2)
                .opacity(0.85)
        }
    }
}

// MARK: - Dynamic Island: Expanded Trailing Buttons

struct DynamicIslandTrailingButtons<Attributes: DownloadActivityPresentation>: View {
    let context: ActivityViewContext<Attributes>

    var body: some View {
        if context.state.downloadState.isUnfinished {
            DownloadActionButtons(context: context, buttonSize: 13)
                .padding(.trailing, 4)
        }
    }
}

// MARK: - Dynamic Island: Compact Leading

struct CompactLeadingView<Attributes: DownloadActivityPresentation>: View {
    let context: ActivityViewContext<Attributes>

    var body: some View {
        HStack(spacing: 4) {
            ZStack {
                Circle()
                    .stroke(Color(hex: "34343A"), lineWidth: 2.5)
                    .frame(width: 20, height: 20)
                Circle()
                    .trim(from: 0, to: context.state.progress)
                    .stroke(
                        accentOnDarkSurface,
                        style: StrokeStyle(lineWidth: 2.5, lineCap: .round)
                    )
                    .frame(width: 20, height: 20)
                    .rotationEffect(.degrees(-90))
            }
            context.attributes.mark(size: 11)
        }
        .padding(.leading, 4)
        .widgetURL(context.attributes.destination)
    }
}

// MARK: - Dynamic Island: Compact Trailing

struct CompactTrailingView<Attributes: DownloadActivityPresentation>: View {
    let context: ActivityViewContext<Attributes>

    var body: some View {
        Text(context.state.percentText)
            .font(.system(size: 11, weight: .bold))
            .foregroundColor(accentOnDarkSurface)
            .padding(.trailing, 4)
            .widgetURL(context.attributes.destination)
    }
}

// MARK: - Dynamic Island: Minimal

struct MinimalView<Attributes: DownloadActivityPresentation>: View {
    let context: ActivityViewContext<Attributes>

    var body: some View {
        ZStack {
            Circle()
                .stroke(Color(hex: "34343A"), lineWidth: 2.5)
            Circle()
                .trim(from: 0, to: context.state.progress)
                .stroke(
                    accentOnDarkSurface,
                    style: StrokeStyle(lineWidth: 2.5, lineCap: .round)
                )
                .rotationEffect(.degrees(-90))
        }
        .padding(3)
        .widgetURL(context.attributes.destination)
    }
}

// MARK: - Shared Components

struct ProgressBarView: View {
    let progress: Double

    var body: some View {
        GeometryReader { geo in
            ZStack(alignment: .leading) {
                Capsule()
                    .fill(Color(hex: "45464F"))
                    .frame(height: 10)
                Capsule()
                    .fill(accentOnDarkSurface)
                    .frame(width: max(0, geo.size.width * progress), height: 10)
                    .animation(.easeInOut(duration: 0.6), value: progress)
            }
        }
        .frame(height: 10)
    }
}

struct LiveActivityButton<I: AppIntent>: View {
    let systemImage: String
    let tint: Color
    var size: CGFloat = 16
    let intent: I

    var body: some View {
        Button(intent: intent) {
            Image(systemName: systemImage)
                .font(.system(size: size, weight: .semibold))
                .foregroundColor(tint)
                .padding(size * 0.75)
                .background(tint.opacity(0.12))
                .clipShape(Circle())
        }
        .buttonStyle(.plain)
    }
}

// MARK: - Helpers

extension Color {
    init(hex: String) {
        var hexStr = hex.trimmingCharacters(in: .whitespacesAndNewlines)
        if hexStr.hasPrefix("#") { hexStr.removeFirst() }
        var rgb: UInt64 = 0
        Scanner(string: hexStr).scanHexInt64(&rgb)
        let r = Double((rgb >> 16) & 0xFF) / 255.0
        let g = Double((rgb >> 8) & 0xFF) / 255.0
        let b = Double(rgb & 0xFF) / 255.0
        self.init(red: r, green: g, blue: b)
    }
}
