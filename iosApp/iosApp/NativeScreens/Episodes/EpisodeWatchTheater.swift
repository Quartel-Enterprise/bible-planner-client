import Shared
import SwiftUI

/// Theater mode, a wide window with the stage across its width on a dark band and, under it, the episode beside the
/// episodes and the transcript. The page scrolls as a whole, and a window too short for the whole video keeps the
/// episode's title in view under it.
struct EpisodeWatchTheaterPage: View {
    /// What the page keeps under the stage: its title and the line below it.
    private static let detailsPeekHeight: CGFloat = 88
    private static let stageMinHeight: CGFloat = 200
    private static let detailsTopSpacing: CGFloat = 16
    /// The panel's segmented control and its spacing, which the transcript leaves in view above it.
    private static let panelHeaderHeight: CGFloat = 64

    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let onFullScreenToggle: () -> Void
    let onTheaterModeToggle: (() -> Void)?
    let onMinimize: () -> Void
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    /// The page's height, measured here so a resize redraws only this page and not the whole player.
    @State private var height: CGFloat?
    @State private var stageHeight: CGFloat = 0
    /// Whether the page has scrolled the stage away, so the transcript fills it. Until then a drag on the transcript
    /// moves the page, as the rest of it does, rather than the lines in the little that shows under the stage.
    @State private var isPanelAtTop = false

    private var stageMaxWidth: CGFloat {
        guard let height, height > 0 else { return .infinity }
        return max(height - Self.detailsPeekHeight, Self.stageMinHeight) * 16 / 9
    }

    private var transcriptHeight: CGFloat {
        max((height ?? 0) - Self.panelHeaderHeight, Self.stageMinHeight)
    }

    var body: some View {
        ScrollView {
            VStack(spacing: Self.detailsTopSpacing) {
                EpisodeWatchStageSlot(
                    state: state,
                    strings: strings,
                    onFullScreenToggle: onFullScreenToggle,
                    onMinimize: onMinimize,
                    onEvent: onEvent,
                    hasMenu: true,
                    isMinimizeDraggable: false,
                    onTheaterModeToggle: onTheaterModeToggle
                )
                .frame(maxWidth: stageMaxWidth)
                .frame(maxWidth: .infinity)
                .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { stageHeight = $0 }
                .background(EpisodeStageColors.background, ignoresSafeAreaEdges: .horizontal)
                HStack(alignment: .top, spacing: 24) {
                    EpisodeWatchDetailsStack(state: state, strings: strings, onEvent: onEvent)
                        .frame(maxWidth: .infinity)
                    EpisodeWatchTabsPanel(
                        state: state,
                        strings: strings,
                        onEvent: onEvent,
                        transcriptHeight: transcriptHeight,
                        isTranscriptScrollEnabled: isPanelAtTop
                    )
                    .frame(width: EpisodeWatchTwoPanePage.panelWidth)
                }
                .padding(.horizontal, 24)
                .padding(.bottom, 16)
            }
        }
        .onScrollGeometryChange(for: Bool.self) { geometry in
            let scrolled = geometry.contentOffset.y + geometry.contentInsets.top
            let left = geometry.contentSize.height + geometry.contentInsets.bottom
                - geometry.contentOffset.y - geometry.containerSize.height
            return scrolled >= stageHeight + Self.detailsTopSpacing - 1 || left <= 1
        } action: { _, isAtTop in
            isPanelAtTop = isAtTop
        }
        .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { height = $0 }
    }
}
