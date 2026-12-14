import Shared
import SwiftUI

/// The episode player: the 16:9 stage or the podcast's transcript, the controls, and the settings sheets.
///
/// A wide window (an iPad, the Mac) keeps the transcript beside the player in both modes, and so does an iPhone on its
/// side in podcast mode. There the video fills the screen instead, with its controls over it for a moment after a tap.
struct EpisodePlayerView: View {
    private static let wideMinWidth: CGFloat = 840

    let model: EpisodePlayerScreenModel
    @State private var localization = NativeLocalization.current()
    @State private var isWide = WideLayout.isLikely(atLeast: EpisodePlayerView.wideMinWidth)
    /// The celebration on screen, kept apart from the state so the alert keeps it while it closes.
    @State private var celebration: PlayerSeriesCelebration?
    @State private var isShown = false
    #if os(iOS)
    @Environment(\.verticalSizeClass) private var verticalSizeClass
    #endif

    /// An iPhone on its side: too short for the stage and its controls one under the other.
    private var isCompactHeight: Bool {
        #if os(iOS)
        verticalSizeClass == .compact
        #else
        false
        #endif
    }

    private var loaded: EpisodePlayerUiStateLoaded? {
        model.state as? EpisodePlayerUiStateLoaded
    }

    private var isFullScreen: Bool {
        isCompactHeight && loaded?.modeKind == .video
    }

    var body: some View {
        let strings = EpisodePlayerText(localization: localization)
        content(strings: strings)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .readsWidth(atLeast: Self.wideMinWidth, $isWide)
            .pageBar { bar in
                bar
                    .navigationTitle(loaded.map(strings.title) ?? "")
                    .inlineNavigationTitle()
                    .toolbar {
                        ToolbarItem(placement: .leadingBar) {
                            Button(action: model.close) {
                                Image(systemName: "chevron.backward")
                            }
                            .accessibilityLabel(strings.text("close"))
                        }
                    }
            }
            .onChange(of: isFullScreen, initial: true) { _, isFullScreen in
                model.setBarHidden(isFullScreen)
            }
            .reportsShown { isShown in
                self.isShown = isShown
                model.send(EpisodePlayerUiEventOnShownChange(isShown: isShown))
            }
            .sheet(item: sheetBinding) { sheet in
                if let loaded {
                    EpisodePlayerSettingsSheet(sheet: sheet, state: loaded, strings: strings, onEvent: model.send)
                }
            }
            .onChange(of: celebrationToShow, initial: true) { _, toShow in
                guard let toShow, celebration == nil else { return }
                celebration = toShow
            }
            .alert(
                celebration.map { seriesStrings.format("series_completed_title", $0.bookName) } ?? "",
                isPresented: Binding(get: { celebration != nil }, set: { if !$0 { dismissCelebration() } }),
                presenting: celebration
            ) { _ in
                Button(seriesStrings.text("series_completed_ok")) { dismissCelebration() }
            } message: { shown in
                Text(seriesStrings.seriesCompletedMessage(episodeCount: shown.episodeCount))
            }
            .environment(\.locale, localization.locale)
            .followingAppLanguage($localization)
    }

    @ViewBuilder
    private func content(strings: EpisodePlayerText) -> some View {
        switch model.state {
        case let loaded as EpisodePlayerUiStateLoaded:
            if isFullScreen {
                FullScreenEpisodePlayer(state: loaded, strings: strings, onClose: model.close, onEvent: model.send)
            } else if isWide || isCompactHeight {
                WideEpisodePlayer(state: loaded, strings: strings, onEvent: model.send)
            } else {
                NarrowEpisodePlayer(state: loaded, strings: strings, onEvent: model.send)
            }
        case let stopped as EpisodePlayerUiStateStopped:
            StoppedEpisodeView(state: stopped, strings: strings) {
                model.send(EpisodePlayerUiEventOnRetryClick.shared)
            }
        default:
            ProgressView()
                .controlSize(.large)
                .accessibilityLabel(strings.text("loading"))
        }
    }

    private var seriesStrings: EpisodesText {
        EpisodesText(localization: localization)
    }

    /// The series this episode completed, once the player is on screen with no settings sheet over it, since the alert
    /// can't show under one or over the page covering it. The countdown to the next episode waits until it's dismissed.
    private var celebrationToShow: PlayerSeriesCelebration? {
        guard isShown, let loaded, loaded.openSheet == nil, let count = loaded.pendingCelebrationEpisodeCount else { return nil }
        return PlayerSeriesCelebration(bookName: loaded.bookName, episodeCount: Int(count.int32Value))
    }

    /// Reports the celebration only once the person dismissed its alert, which is then saved and won't show again. The
    /// button and the alert's own closing both call it, so the copy is cleared first and it reports once.
    private func dismissCelebration() {
        guard let shown = celebration else { return }
        celebration = nil
        model.send(EpisodePlayerUiEventOnSeriesCompletedShown(episodeCount: Int32(shown.episodeCount)))
    }

    /// The sheet the ViewModel has open; a swipe down or a tap outside it dismisses it there.
    private var sheetBinding: Binding<EpisodePlayerSheetKind?> {
        Binding(
            get: { EpisodePlayerSheetKind(loaded?.openSheet) },
            set: { sheet in
                if sheet == nil, loaded?.openSheet != nil {
                    model.send(EpisodePlayerUiEventOnSheetDismiss.shared)
                }
            }
        )
    }
}

/// The series' achievement as the player's alert shows it.
private struct PlayerSeriesCelebration: Equatable {
    let bookName: String
    let episodeCount: Int
}

/// The episode no longer plays (stopped from the notification, an account change, a paywall left), so the screen offers
/// to play it again.
private struct StoppedEpisodeView: View {
    let state: EpisodePlayerUiStateStopped
    let strings: EpisodePlayerText
    let onPlay: () -> Void

    var body: some View {
        ContentUnavailableView {
            Label(state.title ?? strings.episode(state.episodeNumber), systemImage: "play.tv")
        } description: {
            Text(strings.text("stopped"))
        } actions: {
            Button(strings.text("play"), action: onPlay)
                .buttonStyle(.borderedProminent)
                .buttonBorderShape(.capsule)
        }
    }
}

/// A phone held upright: the video scrolls with its controls and the next episode; the podcast keeps its controls
/// pinned under the transcript.
private struct NarrowEpisodePlayer: View {
    private static let columnMaxWidth: CGFloat = 560

    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    var body: some View {
        if state.modeKind == .video {
            ScrollView {
                VStack(spacing: 16) {
                    RoundedEpisodeStage(state: state, strings: strings, onEvent: onEvent)
                    EpisodePlayerControlsSection(state: state, strings: strings, onEvent: onEvent)
                    UpNextCard(state: state, strings: strings, onEvent: onEvent)
                }
                .padding(16)
                .frame(maxWidth: Self.columnMaxWidth)
                .frame(maxWidth: .infinity)
            }
        } else {
            Group {
                if isCramped {
                    // Too short for the controls under a transcript that flexes: the column scrolls, with the
                    // transcript or the status card at a height of its own.
                    ScrollView {
                        podcastColumn(bodyHeight: Self.crampedBodyHeight)
                    }
                } else {
                    podcastColumn(bodyHeight: nil)
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { columnHeight = $0 }
        }
    }

    private static let crampedMaxHeight: CGFloat = 620
    private static let crampedBodyHeight: CGFloat = 320

    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @State private var columnHeight: CGFloat = .infinity

    private var isCramped: Bool {
        columnHeight < Self.crampedMaxHeight || dynamicTypeSize.isAccessibilitySize
    }

    /// The podcast column; the status card (loading, a failure, the end) takes the transcript's place while it shows,
    /// and both fill the height the controls leave unless `bodyHeight` fixes it.
    private func podcastColumn(bodyHeight: CGFloat?) -> some View {
        VStack(spacing: 12) {
            EpisodeHeading(state: state, strings: strings)
            EpisodeModeToggle(mode: state.modeKind, strings: strings, onEvent: onEvent)
            Group {
                if state.isShowingStatusOverlay {
                    PodcastStatusCard(state: state, strings: strings, onEvent: onEvent)
                } else {
                    EpisodeTranscriptList(
                        lines: state.transcript,
                        currentLineNumber: state.currentLineNumber?.int32Value,
                        strings: strings,
                        onEvent: onEvent
                    )
                }
            }
            .frame(minHeight: bodyHeight == nil ? 200 : nil, maxHeight: bodyHeight ?? .infinity)
            .frame(height: bodyHeight)
            EpisodeProgressSlider(state: state, strings: strings, onEvent: onEvent)
            EpisodePlaybackButtons(status: state.statusKind, strings: strings, onEvent: onEvent)
            EpisodeSecondaryActions(state: state, strings: strings, onEvent: onEvent)
            UpNextCard(state: state, strings: strings, onEvent: onEvent)
        }
        .padding(16)
        .frame(maxWidth: Self.columnMaxWidth)
        .frame(maxWidth: .infinity)
    }
}

/// A wide window: the player on the leading side, and the transcript beside it in both modes.
private struct WideEpisodePlayer: View {
    private static let transcriptWidth: CGFloat = 380

    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    var body: some View {
        HStack(alignment: .top, spacing: 24) {
            ScrollView {
                VStack(spacing: 16) {
                    if state.modeKind == .video {
                        RoundedEpisodeStage(state: state, strings: strings, onEvent: onEvent)
                    } else if state.isShowingStatusOverlay {
                        PodcastStatusCard(state: state, strings: strings, onEvent: onEvent)
                            .frame(height: 220)
                    }
                    EpisodePlayerControlsSection(state: state, strings: strings, onEvent: onEvent)
                    UpNextCard(state: state, strings: strings, onEvent: onEvent)
                }
            }
            .frame(maxWidth: .infinity)
            EpisodeTranscriptList(
                lines: state.transcript,
                currentLineNumber: state.currentLineNumber?.int32Value,
                strings: strings,
                onEvent: onEvent
            )
            .frame(maxWidth: Self.transcriptWidth)
        }
        .padding(16)
    }
}

private struct EpisodePlayerControlsSection: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    var body: some View {
        VStack(spacing: 16) {
            EpisodeModeToggle(mode: state.modeKind, strings: strings, onEvent: onEvent)
            EpisodeHeading(state: state, strings: strings)
            EpisodeProgressSlider(state: state, strings: strings, onEvent: onEvent)
            EpisodePlaybackButtons(status: state.statusKind, strings: strings, onEvent: onEvent)
            EpisodeSecondaryActions(state: state, strings: strings, onEvent: onEvent)
        }
    }
}

/// The next episode of the series, under the controls in every layout but the full screen video.
private struct UpNextCard: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    var body: some View {
        if let next = state.nextEpisode {
            EpisodeNextCard(next: next, bookName: state.bookName, strings: strings, onEvent: onEvent)
        }
    }
}

private struct RoundedEpisodeStage: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    var body: some View {
        Color.clear
            .aspectRatio(16 / 9, contentMode: .fit)
            .overlay {
                EpisodeStageView(state: state, strings: strings, isFullScreen: false, onEvent: onEvent)
            }
            .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
    }
}

/// Without the video, loading, a failure and the end of the episode still need the stage's card to show.
private struct PodcastStatusCard: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    var body: some View {
        EpisodeStatusOverlay(state: state, strings: strings, isFullScreen: false, onEvent: onEvent)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(EpisodeStageColors.background)
            .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
    }
}

/// An iPhone on its side in video mode: the video fills the screen. The controls cover it only for a moment after a
/// tap, so the scene stays in view while it plays; a card over the stage (loading, a failure, the end) brings its own
/// buttons, so only the close button stays beside it.
private struct FullScreenEpisodePlayer: View {
    private static let controlsTimeout: Swift.Duration = .seconds(3)

    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let onClose: () -> Void
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    @State private var areControlsShown = true
    @State private var isScrubbing = false
    /// VoiceOver can't tap the picture to bring hidden controls back, so they stay while it runs.
    @Environment(\.accessibilityVoiceOverEnabled) private var isVoiceOverEnabled
    /// Bumped on every touch of the controls, so the timer that hides them starts over.
    @State private var lastTouch = 0

    var body: some View {
        let isShowingStatusOverlay = state.isShowingStatusOverlay
        ZStack {
            EpisodeStageView(state: state, strings: strings, isFullScreen: true, onEvent: onEvent)
                .contentShape(Rectangle())
                .onTapGesture {
                    areControlsShown.toggle()
                    lastTouch += 1
                }
            if areControlsShown || isShowingStatusOverlay {
                controls(isShowingStatusOverlay: isShowingStatusOverlay)
                    .transition(.opacity)
            }
        }
        .background(EpisodeStageColors.background.ignoresSafeArea())
        .animation(.easeInOut(duration: 0.25), value: areControlsShown)
        .environment(\.colorScheme, .dark)
        .onChange(of: isVoiceOverEnabled) { _, isEnabled in
            if isEnabled { areControlsShown = true }
        }
        // A drag cut short by the status card, which takes the slider away, would otherwise keep the controls up.
        .onChange(of: isShowingStatusOverlay) { _, isShowing in
            if isShowing { isScrubbing = false }
        }
        // VoiceOver is part of the key, so turning it on while the controls show cancels the timer that would hide them.
        .task(id: HideKey(
            isShown: areControlsShown,
            touch: lastTouch,
            status: state.statusKind,
            isScrubbing: isScrubbing,
            isVoiceOverEnabled: isVoiceOverEnabled
        )) {
            guard areControlsShown, !isScrubbing, !isVoiceOverEnabled, state.statusKind == .playing else { return }
            try? await Task.sleep(for: Self.controlsTimeout)
            guard !Task.isCancelled else { return }
            areControlsShown = false
        }
    }

    private func controls(isShowingStatusOverlay: Bool) -> some View {
        ZStack {
            if !isShowingStatusOverlay {
                Color.black.opacity(0.35)
                    .ignoresSafeArea()
                    .onTapGesture {
                        areControlsShown = false
                    }
                EpisodePlaybackButtons(status: state.statusKind, strings: strings, skipColor: .white) { event in
                    lastTouch += 1
                    onEvent(event)
                }
                EpisodeProgressSlider(
                    state: state,
                    strings: strings,
                    labelStyle: .white,
                    onScrubbingChange: { isDragging in
                        isScrubbing = isDragging
                        lastTouch += 1
                    },
                    onEvent: onEvent
                )
                .onDisappear { isScrubbing = false }
                .padding(.horizontal, 24)
                .padding(.bottom, 8)
                .frame(maxHeight: .infinity, alignment: .bottom)
            }
            Button(action: onClose) {
                Image(systemName: "chevron.backward")
                    .font(.title3.weight(.semibold))
                    .foregroundStyle(.white)
                    .frame(width: 44, height: 44)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(strings.text("close"))
            .padding(8)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        }
    }

    private struct HideKey: Equatable {
        let isShown: Bool
        let touch: Int
        let status: EpisodePlayerStatusKind
        let isScrubbing: Bool
        let isVoiceOverEnabled: Bool
    }
}
