import Shared
import SwiftUI

/// The episode's watch page: the 16:9 stage with its controls over it, then the episode's title, its capsules and the
/// series, or the transcript in their place; the settings open from the stage's gear as sheets.
///
/// An iPhone on its side fills the screen with the video, the episodes and the transcript a tap away in a panel; in
/// audio only, with no video to show, it puts the controls beside them instead. A wide window (an iPad, the Mac) keeps
/// the stage and the episodes side by side under the page's bar.
struct EpisodePlayerView: View {
    private static let wideMinWidth: CGFloat = 840

    let model: EpisodePlayerScreenModel
    @State private var localization = NativeLocalization.current()
    @State private var isWide = WideLayout.isLikely(atLeast: EpisodePlayerView.wideMinWidth)
    @State private var isShown = false
    /// Full screen asked for from the stage's button, before (or without) a turn of the phone.
    @State private var isFullScreenRequested = false
    /// Whether a download's removal question is up, which the series' celebration waits for: no alert shows over it.
    @State private var isRowDialogShown = false
    #if os(iOS)
    @Environment(\.verticalSizeClass) private var verticalSizeClass
    #endif

    /// An iPhone on its side: too short for the stage and the page one under the other.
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

    private var hasNoVideo: Bool {
        model.state is EpisodePlayerUiStateStopped || loaded?.isAudioOnly == true
    }

    private var isFullScreen: Bool {
        guard let loaded, !loaded.isAudioOnly else { return false }
        return isCompactHeight || isFullScreenRequested
    }

    /// An iPhone's watch page draws its own way out (the stage's chevron, or a close button while there is no stage),
    /// so it hides the page's bar from the start; an iPad and the Mac keep theirs, full screen aside.
    private var isBarHidden: Bool {
        isFullScreen || isPhone
    }

    private var isPhone: Bool {
        #if os(iOS)
        UIDevice.current.userInterfaceIdiom == .phone
        #else
        false
        #endif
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
            .onChange(of: isBarHidden, initial: true) { _, isHidden in
                model.setBarHidden(isHidden)
            }
            #if os(iOS)
            .persistentSystemOverlays(isFullScreen ? .hidden : .automatic)
            .statusBarHidden(isFullScreen)
            #endif
            // Turned back upright, the phone leaves the full screen it was turned for.
            .onChange(of: isCompactHeight) { wasCompact, isCompact in
                if wasCompact, !isCompact { isFullScreenRequested = false }
            }
            // Audio only, or a stopped episode, has no video to fill the screen with, so the video coming back later
            // doesn't jump into it.
            .onChange(of: hasNoVideo) { _, hasNoVideo in
                if hasNoVideo, isFullScreenRequested {
                    isFullScreenRequested = false
                    if isCompactHeight { PlayerOrientation.request(isLandscape: false) }
                }
            }
            .reportsShown { isShown in
                self.isShown = isShown
                model.send(EpisodePlayerUiEventOnShownChange(isShown: isShown))
                // A screen opened over full screen (the reader, the paywall) shouldn't open on its side.
                if !isShown, isFullScreenRequested {
                    isFullScreenRequested = false
                    PlayerOrientation.request(isLandscape: false)
                }
            }
            .reportsAppVisible { isVisible in
                model.send(EpisodePlayerUiEventOnVisibleChange(isVisible: isVisible))
            }
            .sheet(item: sheetBinding) { sheet in
                if let loaded {
                    EpisodePlayerSettingsSheet(sheet: sheet, state: loaded, strings: strings, onEvent: model.send)
                }
            }
            .seriesCompletedAlert(toShow: celebrationToShow, strings: EpisodesText(localization: localization)) {
                model.send(EpisodePlayerUiEventOnSeriesCompletedShown(episodeCount: Int32($0)))
            }
            .environment(\.isEpisodeRowDialogShown, $isRowDialogShown)
            .environment(\.locale, localization.locale)
            .followingAppLanguage($localization)
    }

    /// Full screen turns an iPhone on its side, and leaving it turns the phone upright again; a window that can't turn
    /// (an iPad, the Mac) fills itself with the stage instead.
    private func toggleFullScreen() {
        let isEntering = !isFullScreen
        isFullScreenRequested = isEntering
        PlayerOrientation.request(isLandscape: isEntering)
    }

    @ViewBuilder
    private func content(strings: EpisodePlayerText) -> some View {
        switch model.state {
        case let loaded as EpisodePlayerUiStateLoaded:
            if isFullScreen {
                EpisodeWatchFullScreen(
                    state: loaded,
                    strings: strings,
                    onFullScreenToggle: toggleFullScreen,
                    onEvent: model.send
                )
            } else if isCompactHeight {
                EpisodeWatchAudioLandscape(state: loaded, strings: strings, onMinimize: model.close, onEvent: model.send)
            } else if isWide {
                WideEpisodeWatchPage(
                    state: loaded,
                    strings: strings,
                    onFullScreenToggle: toggleFullScreen,
                    onMinimize: model.close,
                    onEvent: model.send
                )
            } else {
                NarrowEpisodeWatchPage(
                    state: loaded,
                    strings: strings,
                    onFullScreenToggle: toggleFullScreen,
                    onMinimize: model.close,
                    onEvent: model.send
                )
            }
        case let stopped as EpisodePlayerUiStateStopped:
            StoppedEpisodeView(state: stopped, strings: strings) {
                model.send(EpisodePlayerUiEventOnRetryClick.shared)
            }
            .overlay(alignment: .topLeading) { closeButton(strings: strings) }
        default:
            ProgressView()
                .controlSize(.large)
                .accessibilityLabel(strings.text("loading"))
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .overlay(alignment: .topLeading) { closeButton(strings: strings) }
        }
    }

    /// The way out where there is no stage to draw one, on an iPhone, whose page has no bar.
    @ViewBuilder
    private func closeButton(strings: EpisodePlayerText) -> some View {
        if isPhone {
            Button(action: model.close) {
                Image(systemName: "chevron.down")
                    .font(.title3.weight(.semibold))
                    .frame(width: 44, height: 44)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(strings.text("minimize"))
            .padding(6)
        }
    }

    /// The series this episode completed, once the player is on screen with no settings sheet over it, since the alert
    /// can't show under one or over the page covering it. The countdown to the next episode waits until it's dismissed.
    private var celebrationToShow: SeriesCelebration? {
        guard isShown, !isRowDialogShown, let loaded, loaded.openSheet == nil,
              let count = loaded.pendingCelebrationEpisodeCount
        else {
            return nil
        }
        return SeriesCelebration(bookName: loaded.bookName, episodeCount: Int(count.int32Value))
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

/// A phone held upright: the stage stays at the top while the details, the capsules and the series scroll under it; an
/// open transcript takes their place.
private struct NarrowEpisodeWatchPage: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let onFullScreenToggle: () -> Void
    let onMinimize: () -> Void
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    var body: some View {
        VStack(spacing: 0) {
            PageStage(
                state: state,
                strings: strings,
                cornerRadius: 0,
                onFullScreenToggle: onFullScreenToggle,
                onMinimize: onMinimize,
                onEvent: onEvent
            )
            if state.isTranscriptOpen {
                EpisodeWatchTranscriptPanel(state: state, strings: strings, onEvent: onEvent)
            } else {
                ScrollView {
                    VStack(alignment: .leading, spacing: 16) {
                        EpisodeWatchDetails(state: state, strings: strings)
                        EpisodeWatchActions(state: state, strings: strings, onEvent: onEvent)
                        EpisodeWatchSeriesCard(state: state, strings: strings, onEvent: onEvent)
                    }
                    .padding(16)
                }
            }
        }
        .background(Color(uiColor: .systemGroupedBackground))
    }
}

/// A wide window: the stage, the details and the capsules on the leading side, and the episodes and the transcript
/// beside them.
private struct WideEpisodeWatchPage: View {
    private static let panelWidth: CGFloat = 400

    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let onFullScreenToggle: () -> Void
    let onMinimize: () -> Void
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    var body: some View {
        HStack(alignment: .top, spacing: 24) {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    PageStage(
                        state: state,
                        strings: strings,
                        cornerRadius: 16,
                        onFullScreenToggle: onFullScreenToggle,
                        onMinimize: onMinimize,
                        onEvent: onEvent
                    )
                    EpisodeWatchDetails(state: state, strings: strings)
                    EpisodeWatchActions(state: state, strings: strings, onEvent: onEvent, isTranscriptBeside: true)
                }
            }
            .frame(maxWidth: .infinity)
            EpisodeWatchTabsPanel(state: state, strings: strings, onEvent: onEvent)
                .frame(maxWidth: Self.panelWidth)
        }
        .padding(16)
    }
}

/// The 16:9 stage of a page, rounded where it sits on the page's background.
private struct PageStage: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let cornerRadius: CGFloat
    let onFullScreenToggle: () -> Void
    let onMinimize: () -> Void
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    var body: some View {
        Color.clear
            .aspectRatio(16 / 9, contentMode: .fit)
            .overlay {
                EpisodeWatchStage(
                    state: state,
                    strings: strings,
                    isFullScreen: false,
                    onFullScreenToggle: onFullScreenToggle,
                    onMinimize: onMinimize,
                    onEvent: onEvent
                )
            }
            .clipShape(RoundedRectangle(cornerRadius: cornerRadius, style: .continuous))
    }
}

/// Turns an iPhone to the side for full screen and back upright after it. Nothing on an iPad or the Mac.
enum PlayerOrientation {
    static func request(isLandscape: Bool) {
        #if os(iOS)
        guard UIDevice.current.userInterfaceIdiom == .phone,
              let scene = UIApplication.shared.connectedScenes.first(where: { $0.activationState == .foregroundActive })
              as? UIWindowScene
        else { return }
        scene.requestGeometryUpdate(.iOS(interfaceOrientations: isLandscape ? .landscapeRight : .portrait))
        #endif
    }
}
