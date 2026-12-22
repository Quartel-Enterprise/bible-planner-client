import Shared
import SwiftUI

/// The 16:9 stage of a page, rounded where it sits on the page's background and with the video's menu where a pointer
/// right-clicks it (an iPad with a trackpad, the Mac; a long press on an iPad's screen opens it too).
struct EpisodeWatchStageSlot: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let onFullScreenToggle: () -> Void
    let onMinimize: () -> Void
    let onEvent: (any EpisodePlayerUiEvent) -> Void
    var cornerRadius: CGFloat = 0
    var hasControls = true
    var hasMenu = false
    /// Off in a scrolling column (`EpisodeMinimizeDragModifier.isDragEnabled`).
    var isMinimizeDraggable = true
    /// Turns theater mode on or off, where the page is wide enough for it.
    var onTheaterModeToggle: (() -> Void)? = nil

    var body: some View {
        Color.clear
            .aspectRatio(16 / 9, contentMode: .fit)
            .overlay {
                EpisodeWatchStage(
                    state: state,
                    strings: strings,
                    isFullScreen: false,
                    onFullScreenToggle: onFullScreenToggle,
                    onTheaterModeToggle: onTheaterModeToggle,
                    hasControls: hasControls,
                    // Why: without a menu there is no menu interaction at all, so a phone's long press and drags stay
                    // the stage's own.
                    menu: hasMenu ? AnyView(EpisodeStageMenu(
                        state: state,
                        strings: strings,
                        onFullScreenToggle: onFullScreenToggle,
                        onTheaterModeToggle: onTheaterModeToggle,
                        onMinimize: onMinimize,
                        onEvent: onEvent
                    )) : nil,
                    onMinimize: onMinimize,
                    onEvent: onEvent
                )
            }
            .clipShape(RoundedRectangle(cornerRadius: cornerRadius, style: .continuous))
            #if os(iOS)
            .modifier(EpisodeMinimizeDragModifier(isDragEnabled: isMinimizeDraggable))
            #endif
    }
}

/// The video's menu: the episode's link (as it is, or at this moment), the player (minimize, full screen, theater mode,
/// audio only, subtitles, transcript) and then the episode (completed, its chapter in the reader, its download).
struct EpisodeStageMenu: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let onFullScreenToggle: () -> Void
    let onTheaterModeToggle: (() -> Void)?
    let onMinimize: () -> Void
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    var body: some View {
        let episodesText = EpisodesText(localization: strings.localization)
        Section {
            Button(strings.text("copy_link"), systemImage: "link") {
                copyLink(state.shareLink, hasStartTime: false)
            }
            if let linkAtPosition = state.shareLinkAtPosition {
                Button(
                    strings.format("copy_link_at", strings.clock(state.positionSeconds)),
                    systemImage: "clock"
                ) {
                    copyLink(linkAtPosition, hasStartTime: true)
                }
            }
        }
        Section {
            Button(strings.text("minimize"), systemImage: "chevron.down", action: onMinimize)
            if !state.isAudioOnly {
                Button(strings.text("full_screen"), systemImage: "arrow.up.left.and.arrow.down.right", action: onFullScreenToggle)
            }
            if let onTheaterModeToggle {
                Button(
                    strings.text(state.theaterModeLabelKey),
                    systemImage: state.theaterModeSymbol,
                    action: onTheaterModeToggle
                )
            }
            Toggle(isOn: Binding(
                get: { state.isAudioOnly },
                set: { isEnabled in onEvent(EpisodePlayerUiEventOnAudioOnlyToggle(isEnabled: isEnabled)) }
            )) {
                Label(strings.text("audio_only"), systemImage: "headphones")
            }
            Button(
                strings.text(state.isSubtitlesEnabled ? "hide_subtitles" : "show_subtitles"),
                systemImage: state.isSubtitlesEnabled ? "captions.bubble.fill" : "captions.bubble"
            ) {
                onEvent(EpisodePlayerUiEventOnSubtitlesToggle(isEnabled: !state.isSubtitlesEnabled))
            }
            Button(
                strings.text(state.isTranscriptOpen ? "close_transcript" : "open_transcript"),
                systemImage: "text.quote"
            ) {
                onEvent(
                    state.isTranscriptOpen
                        ? EpisodePlayerUiEventOnTranscriptClose.shared
                        : EpisodePlayerUiEventOnTranscriptOpen.shared
                )
            }
        }
        Section {
            Button(
                episodesText.listenedToggleLabel(isFinished: state.isFinished),
                systemImage: state.isFinished ? "circle.dashed" : "checkmark.circle"
            ) {
                onEvent(
                    EpisodePlayerUiEventOnFinishedToggle(episodeNumber: state.episodeNumber, isFinished: !state.isFinished)
                )
            }
            if let chapter = state.firstChapter?.intValue {
                // The reader takes the chapter as it is written in the app's language, "Genesis 1".
                let reference = strings.format("chapter", state.bookName, chapter)
                Button(strings.format("open_reference", reference), systemImage: "book") {
                    onEvent(EpisodePlayerUiEventOnReferenceClick(reference: reference))
                }
            }
            if case .notDownloaded = EpisodeRowDownloadKind(state.download) {
                Button(episodesText.text("download"), systemImage: "arrow.down.circle") {
                    onEvent(EpisodePlayerUiEventOnDownloadClick(episodeNumber: state.episodeNumber))
                }
            }
        }
    }

    private func copyLink(_ link: String, hasStartTime: Bool) {
        PlatformActions.copy(link)
        onEvent(
            EpisodePlayerUiEventOnLinkShare(
                bookId: state.bookId,
                episodeNumber: state.episodeNumber,
                method: .clipboard,
                source: .contextMenu,
                hasStartTime: hasStartTime
            )
        )
    }
}

/// The episode under the stage on a wide page: its title, the capsules and its parts.
struct EpisodeWatchDetailsStack: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            EpisodeWatchDetails(state: state, strings: strings)
            EpisodeWatchActions(state: state, strings: strings, onEvent: onEvent, isCompact: false)
            EpisodeWatchParts(state: state, strings: strings, onEvent: onEvent)
        }
    }
}

/// A wide window (an iPad on its side, the Mac): the stage, the details and the capsules on the leading side, and the
/// episodes and the transcript as tabs in a column beside them.
struct EpisodeWatchTwoPanePage: View {
    static let panelWidth: CGFloat = 400

    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let onFullScreenToggle: () -> Void
    let onTheaterModeToggle: (() -> Void)?
    let onMinimize: () -> Void
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    var body: some View {
        HStack(alignment: .top, spacing: 24) {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    EpisodeWatchStageSlot(
                        state: state,
                        strings: strings,
                        onFullScreenToggle: onFullScreenToggle,
                        onMinimize: onMinimize,
                        onEvent: onEvent,
                        cornerRadius: 16,
                        hasMenu: true,
                        isMinimizeDraggable: false,
                        onTheaterModeToggle: onTheaterModeToggle
                    )
                    EpisodeWatchDetailsStack(state: state, strings: strings, onEvent: onEvent)
                }
                .padding(.bottom, 16)
            }
            .frame(maxWidth: .infinity)
            EpisodeWatchTabsPanel(state: state, strings: strings, onEvent: onEvent)
                .frame(width: Self.panelWidth)
        }
        .padding(.horizontal, 24)
        .padding(.top, 16)
    }
}

/// One column for a tall window (an iPad held upright, a narrow Mac window): the stage across the width, letterboxed
/// where the window is too short for it, and the text no wider than reads well.
struct EpisodeWatchColumnPage: View {
    private static let textMaxWidth: CGFloat = 680
    /// The share of a short window's height the stage keeps, so the page still shows under it.
    private static let stageMaxHeightFraction: CGFloat = 0.5

    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let onFullScreenToggle: () -> Void
    let onMinimize: () -> Void
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    /// The page's height, measured here so a resize redraws only this column and not the whole player.
    @State private var height: CGFloat?

    /// The stage's widest, so it keeps to part of a short window's height.
    private var stageMaxWidth: CGFloat {
        guard let height, height > 0 else { return .infinity }
        return height * Self.stageMaxHeightFraction * 16 / 9
    }

    var body: some View {
        VStack(spacing: 0) {
            EpisodeWatchStageSlot(
                state: state,
                strings: strings,
                onFullScreenToggle: onFullScreenToggle,
                onMinimize: onMinimize,
                onEvent: onEvent,
                hasMenu: true
            )
            .frame(maxWidth: stageMaxWidth)
            .frame(maxWidth: .infinity)
            // Only behind the stage: the page's bar above it keeps its own background.
            .background(EpisodeStageColors.background, ignoresSafeAreaEdges: [])
            if state.isTranscriptOpen {
                EpisodeWatchTranscriptPanel(state: state, strings: strings, onEvent: onEvent)
                    .frame(maxWidth: Self.textMaxWidth)
                    .frame(maxWidth: .infinity)
            } else {
                ScrollView {
                    VStack(alignment: .leading, spacing: 16) {
                        EpisodeWatchDetailsStack(state: state, strings: strings, onEvent: onEvent)
                        EpisodeWatchSeriesCard(state: state, strings: strings, onEvent: onEvent)
                    }
                    .padding(16)
                    .frame(maxWidth: Self.textMaxWidth)
                    .frame(maxWidth: .infinity)
                }
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { height = $0 }
        .background(Color(uiColor: .systemGroupedBackground))
    }
}

/// The keys a video player answers to: space plays and pauses (not under a status card), the left and right arrows skip
/// 10 seconds, and T turns theater mode on and off where the page has room for it, on the Mac and on an iPad with a
/// keyboard. The page takes keyboard focus for them, and a control focused inside it (a
/// capsule, a row, the segmented control) answers its own space and arrows first.
private struct EpisodeWatchKeys: ViewModifier {
    private static let theaterCharacters = CharacterSet(charactersIn: "tT")

    let state: EpisodePlayerUiStateLoaded?
    let isEnabled: Bool
    let onTheaterModeToggle: (() -> Void)?
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    @FocusState private var isFocused: Bool

    func body(content: Content) -> some View {
        content
            .focusable(isEnabled && state != nil)
            .focusEffectDisabled()
            .focused($isFocused)
            // Why: the page appears before it is reported shown and while the episode loads, when it can't take
            // focus yet, and it takes it back when a page pushed over it leaves.
            .onChange(of: isEnabled && state != nil, initial: true) { _, canFocus in
                if canFocus { isFocused = true }
            }
            .onKeyPress(.space) {
                // Why: a status card (loading, a failure, the end) has its own buttons, and the stage's play button
                // hides under it.
                guard isEnabled, let state, !state.isShowingStatusOverlay else { return .ignored }
                onEvent(EpisodePlayerUiEventOnPlayPauseClick.shared)
                return .handled
            }
            .onKeyPress(.leftArrow) { skip(EpisodePlayerUiEventOnSkipBackwardClick.shared) }
            .onKeyPress(.rightArrow) { skip(EpisodePlayerUiEventOnSkipForwardClick.shared) }
            .onKeyPress(characters: Self.theaterCharacters, phases: .down) { press in
                // Command-T and the like belong to the system.
                guard isEnabled, press.modifiers.isSubset(of: [.shift, .capsLock]), let onTheaterModeToggle
                else { return .ignored }
                onTheaterModeToggle()
                return .handled
            }
    }

    /// Nothing to skip in while the episode loads or after it failed, as for the buttons.
    private func skip(_ event: any EpisodePlayerUiEvent) -> KeyPress.Result {
        guard isEnabled, let state, state.canSkip else { return .ignored }
        onEvent(event)
        return .handled
    }
}

extension View {
    func episodeWatchKeys(
        state: EpisodePlayerUiStateLoaded?,
        isEnabled: Bool,
        onTheaterModeToggle: (() -> Void)?,
        onEvent: @escaping (any EpisodePlayerUiEvent) -> Void
    ) -> some View {
        modifier(EpisodeWatchKeys(
            state: state,
            isEnabled: isEnabled,
            onTheaterModeToggle: onTheaterModeToggle,
            onEvent: onEvent
        ))
    }
}
