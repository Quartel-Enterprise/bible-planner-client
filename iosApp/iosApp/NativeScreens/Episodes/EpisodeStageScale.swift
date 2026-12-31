import SwiftUI

/// How much larger than on a phone the words over the picture are, so they keep their proportion on a wide stage.
enum EpisodeStageScale {
    /// The stage's width whose words read right at the system's text sizes, which are smaller on the Mac.
    #if os(macOS)
    private static let referenceWidth: CGFloat = 560
    #else
    private static let referenceWidth: CGFloat = 760
    #endif

    /// Never below the system's sizes, and always at them on an iPhone, which has a stage of its own size.
    static func forStage(width: CGFloat) -> CGFloat {
        hasLargeStage ? max(width / referenceWidth, 1) : 1
    }

    /// The Mac and the iPad, whose stage can be large and is looked at from farther away.
    static var hasLargeStage: Bool {
        #if os(iOS)
        UIDevice.current.userInterfaceIdiom != .phone
        #else
        true
        #endif
    }
}

extension EnvironmentValues {
    @Entry var episodeStageScale: CGFloat = 1
}

/// Hands the words over the picture their size, measured on the stage they fill.
struct EpisodeStageScaled<Content: View>: View {
    @ViewBuilder let content: Content

    var body: some View {
        GeometryReader { proxy in
            content
                .frame(width: proxy.size.width, height: proxy.size.height)
                .environment(\.episodeStageScale, EpisodeStageScale.forStage(width: proxy.size.width))
        }
    }
}

/// A text style of the stage, larger on a large stage. Drawn at that size rather than scaled up, so it stays sharp.
private struct EpisodeStageFont: ViewModifier {
    let style: Font.TextStyle
    let design: Font.Design
    let weight: Font.Weight
    @Environment(\.episodeStageScale) private var scale
    @ScaledMetric private var pointSize: CGFloat

    init(style: Font.TextStyle, design: Font.Design, weight: Font.Weight) {
        self.style = style
        self.design = design
        self.weight = weight
        _pointSize = ScaledMetric(wrappedValue: Self.basePointSize(style), relativeTo: style)
    }

    func body(content: Content) -> some View {
        content.font(
            scale > 1
                ? .system(size: pointSize * scale, weight: weight, design: design)
                : .system(style, design: design).weight(weight)
        )
    }

    /// The system's size of `style` at the default text size.
    private static func basePointSize(_ style: Font.TextStyle) -> CGFloat {
        // Every style named, so a style the stage starts using doesn't fall to a caption's size.
        #if os(macOS)
        switch style {
        case .largeTitle: 26
        case .title: 22
        case .title2: 17
        case .title3: 15
        case .headline, .body: 13
        case .callout: 12
        case .subheadline: 11
        case .footnote, .caption, .caption2: 10
        @unknown default: 13
        }
        #else
        switch style {
        case .largeTitle: 34
        case .title: 28
        case .title2: 22
        case .title3: 20
        case .headline, .body: 17
        case .callout: 16
        case .subheadline: 15
        case .footnote: 13
        case .caption: 12
        case .caption2: 11
        @unknown default: 17
        }
        #endif
    }
}

extension View {
    func episodeStageFont(
        _ style: Font.TextStyle,
        design: Font.Design = .default,
        weight: Font.Weight = .regular
    ) -> some View {
        modifier(EpisodeStageFont(style: style, design: design, weight: weight))
    }
}
