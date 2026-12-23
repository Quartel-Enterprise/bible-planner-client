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

    @State private var positionLink = EpisodePositionLink()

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
                    menu: hasMenu ? EpisodeStageMenu(
                        content: EpisodeStageMenuContent(state: state, strings: strings),
                        strings: strings,
                        positionLink: positionLink,
                        onFullScreenToggle: onFullScreenToggle,
                        onTheaterModeToggle: onTheaterModeToggle,
                        onMinimize: onMinimize,
                        onEvent: onEvent
                    ) : nil,
                    onMinimize: onMinimize,
                    onEvent: onEvent
                )
            }
            .clipShape(RoundedRectangle(cornerRadius: cornerRadius, style: .continuous))
            #if os(iOS)
            .modifier(EpisodeMinimizeDragModifier(isDragEnabled: isMinimizeDraggable))
            #endif
            .onChange(of: hasMenu ? state.shareLinkAtPosition : nil, initial: true) { _, link in
                positionLink.url = link
            }
    }
}

/// The episode's link at the moment being played, read by the menu only when it is tapped.
/// Why: not observable, since a menu that followed the position would be rebuilt while it is open.
final class EpisodePositionLink {
    var url: String?
}

/// What the entries of the video's menu show, and nothing that moves with the playback but the Mac's timed link.
struct EpisodeStageMenuContent: Equatable {
    let bookId: BookId
    let bookName: String
    let episodeNumber: Int32
    let firstChapter: Int?
    let shareLink: String
    let hasLinkAtPosition: Bool
    /// The link at this moment with its time, on the Mac only: a menu that changes while it is open loses no click there.
    let timedLink: TimedLink?
    let isAudioOnly: Bool
    let theaterModeLabelKey: String
    let theaterModeSymbol: String
    let isSubtitlesEnabled: Bool
    let isTranscriptOpen: Bool
    let isFinished: Bool
    let isDownloadable: Bool

    struct TimedLink: Equatable {
        let url: String
        let clock: String
    }

    init(state: EpisodePlayerUiStateLoaded, strings: EpisodePlayerText) {
        bookId = state.bookId
        bookName = state.bookName
        episodeNumber = state.episodeNumber
        firstChapter = state.firstChapter?.intValue
        shareLink = state.shareLink
        hasLinkAtPosition = state.shareLinkAtPosition != nil
        #if os(macOS)
        timedLink = state.shareLinkAtPosition.map { url in
            TimedLink(url: url, clock: strings.clock(state.positionSeconds))
        }
        #else
        timedLink = nil
        #endif
        isAudioOnly = state.isAudioOnly
        theaterModeLabelKey = state.theaterModeLabelKey
        theaterModeSymbol = state.theaterModeSymbol
        isSubtitlesEnabled = state.isSubtitlesEnabled
        isTranscriptOpen = state.isTranscriptOpen
        isFinished = state.isFinished
        isDownloadable = EpisodeRowDownloadKind(state.download) == .notDownloaded
    }
}

/// The video's menu: the episode's link (as it is, or at this moment), the player (minimize, full screen, theater mode,
/// audio only, subtitles, transcript) and then the episode (completed, its chapter in the reader, its download).
///
/// Why: the iPad drops the tap in progress whenever an open menu is rebuilt, and the player's state is new several times
/// a second while an episode plays. Equal menus are not rebuilt, so what an entry shows has to be in the content, and
/// what moves with the playback has to be read when the entry is tapped. An environment value that changes above the
/// stage rebuilds the menu all the same, so none may follow the playback.
struct EpisodeStageMenu: View, Equatable {
    let content: EpisodeStageMenuContent
    let strings: EpisodePlayerText
    let positionLink: EpisodePositionLink
    let onFullScreenToggle: () -> Void
    let onTheaterModeToggle: (() -> Void)?
    let onMinimize: () -> Void
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    /// Leaves the actions out, as they are new on every update: an equal menu keeps the ones it was built with, so they
    /// may only capture what the content covers, or what they read when they run (the page's model, `positionLink`).
    static func == (lhs: EpisodeStageMenu, rhs: EpisodeStageMenu) -> Bool {
        lhs.content == rhs.content
            && lhs.strings == rhs.strings
            && (lhs.onTheaterModeToggle == nil) == (rhs.onTheaterModeToggle == nil)
    }

    var body: some View {
        let episodesText = EpisodesText(localization: strings.localization)
        Section {
            Button(strings.text("copy_link"), systemImage: "link") {
                copyLink(content.shareLink, hasStartTime: false)
            }
            if let timedLink = content.timedLink {
                Button(strings.format("copy_link_at_time", timedLink.clock), systemImage: "clock") {
                    copyLink(timedLink.url, hasStartTime: true)
                }
            } else if content.hasLinkAtPosition {
                Button(strings.text("copy_link_at"), systemImage: "clock") {
                    // Why: the episode may have ended with the menu open, which leaves no moment to link to.
                    copyLink(positionLink.url ?? content.shareLink, hasStartTime: positionLink.url != nil)
                }
            }
        }
        Section {
            Button(strings.text("minimize"), systemImage: "chevron.down", action: onMinimize)
            if !content.isAudioOnly {
                Button(strings.text("full_screen"), systemImage: "arrow.up.left.and.arrow.down.right", action: onFullScreenToggle)
            }
            if let onTheaterModeToggle {
                Button(
                    strings.text(content.theaterModeLabelKey),
                    systemImage: content.theaterModeSymbol,
                    action: onTheaterModeToggle
                )
            }
            Toggle(isOn: Binding(
                get: { content.isAudioOnly },
                set: { isEnabled in onEvent(EpisodePlayerUiEventOnAudioOnlyToggle(isEnabled: isEnabled)) }
            )) {
                Label(strings.text("audio_only"), systemImage: "headphones")
            }
            Button(
                strings.text(content.isSubtitlesEnabled ? "hide_subtitles" : "show_subtitles"),
                systemImage: content.isSubtitlesEnabled ? "captions.bubble.fill" : "captions.bubble"
            ) {
                onEvent(EpisodePlayerUiEventOnSubtitlesToggle(isEnabled: !content.isSubtitlesEnabled))
            }
            Button(
                strings.text(content.isTranscriptOpen ? "close_transcript" : "open_transcript"),
                systemImage: "text.quote"
            ) {
                onEvent(
                    content.isTranscriptOpen
                        ? EpisodePlayerUiEventOnTranscriptClose.shared
                        : EpisodePlayerUiEventOnTranscriptOpen.shared
                )
            }
        }
        Section {
            Button(
                episodesText.listenedToggleLabel(isFinished: content.isFinished),
                systemImage: content.isFinished ? "circle.dashed" : "checkmark.circle"
            ) {
                onEvent(
                    EpisodePlayerUiEventOnFinishedToggle(episodeNumber: content.episodeNumber, isFinished: !content.isFinished)
                )
            }
            if let chapter = content.firstChapter {
                // The reader takes the chapter as it is written in the app's language, "Genesis 1".
                let reference = strings.format("chapter", content.bookName, chapter)
                Button(strings.format("open_reference", reference), systemImage: "book") {
                    onEvent(EpisodePlayerUiEventOnReferenceClick(reference: reference))
                }
            }
            if content.isDownloadable {
                Button(episodesText.text("download"), systemImage: "arrow.down.circle") {
                    onEvent(EpisodePlayerUiEventOnDownloadClick(episodeNumber: content.episodeNumber))
                }
            }
        }
        Section {
            Button(strings.text("shortcuts"), systemImage: "keyboard") {
                onEvent(EpisodePlayerUiEventOnSheetOpen(sheet: .shortcuts))
            }
        }
    }

    private func copyLink(_ link: String, hasStartTime: Bool) {
        PlatformActions.copy(link)
        onEvent(
            EpisodePlayerUiEventOnLinkShare(
                bookId: content.bookId,
                episodeNumber: content.episodeNumber,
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
