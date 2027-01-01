import Shared
import SwiftUI

/// The episode's watch page: the 16:9 stage with its controls over it, then the episode's title, its capsules and the
/// series, or the transcript in their place; the settings open from the stage's gear as sheets.
///
/// An iPhone on its side fills the screen with the video, the episodes and the transcript a tap away in a panel; in
/// audio only, with no video to show, it puts the controls beside them instead. A wide window (an iPad on its side, the
/// Mac) keeps the stage and the episodes side by side under the page's bar, or the stage across both in theater mode,
/// and a tall one (an iPad held upright, a narrow Mac window) keeps one column with the text at a readable width. An
/// open iPhone Duo keeps everything clear of its fold, and half folded it leaves the video alone on the half that
/// stands.
struct EpisodePlayerView: View {
    private static let twoPaneMinWidth: CGFloat = 840

    let model: EpisodePlayerScreenModel
    @State private var localization = NativeLocalization.current()
    /// Whether the page is wide enough for the two panes, nil until it is measured. The page keeps this, not its size,
    /// so a resize that doesn't cross the threshold doesn't redraw it.
    @State private var isTwoPaneWide: Bool?
    /// The two panes or one column before the page is measured, so its first frame doesn't jump between them.
    @State private var isLikelyTwoPane = EpisodePlayerView.guessesTwoPane()
    @State private var fold = ReaderFold()
    @State private var isShown = false
    /// Full screen asked for from the stage's button, before (or without) a turn of the phone.
    @State private var isFullScreenRequested = false
    /// The episodes and the transcript beside the video in full screen.
    @State private var isFullScreenPanelOpen = false
    /// The last skip a key made, which the stage shows.
    @State private var keySkip: EpisodeKeySkip?
    /// Whether a download's removal question is up, which the series' celebration waits for: no alert shows over it.
    @State private var isRowDialogShown = false
    /// The speed panel waits for the settings sheet it was opened from to finish going away, since a popover can't
    /// show while a sheet of the same view is still leaving.
    @State private var isSpeedPanelShown = false
    #if os(iOS)
    @Environment(\.verticalSizeClass) private var verticalSizeClass
    @State private var pictureInPicture = EpisodePictureInPicture()
    #endif
    @State private var isAppVisible = true

    /// An iPhone on its side: too short for the stage and the page one under the other. An open Duo on its side is
    /// short too, but has room for its own split.
    private var isPhoneOnItsSide: Bool {
        #if os(iOS)
        verticalSizeClass == .compact && !fold.isOpen
        #else
        false
        #endif
    }

    /// A first guess at the two panes: a wide enough window, held on its side on an iPad.
    private static func guessesTwoPane() -> Bool {
        guard WideLayout.isLikely(atLeast: twoPaneMinWidth) else { return false }
        #if os(iOS)
        let screen = UIScreen.main.bounds.size
        return screen.width > screen.height
        #else
        return true
        #endif
    }

    /// Wide enough for the two panes: on an iPad also held on its side, so a large one held upright keeps one column.
    private static func isWideForTwoPanes(_ size: CGSize) -> Bool? {
        guard size != .zero else { return nil }
        #if os(macOS)
        return size.width >= twoPaneMinWidth
        #else
        return size.width >= twoPaneMinWidth && size.width > size.height
        #endif
    }

    /// An iPad or the Mac, whose pages keep their bar and whose video has a menu for the pointer.
    private var isRegularDevice: Bool {
        !isPhone
    }

    private var loaded: EpisodePlayerUiStateLoaded? {
        model.state as? EpisodePlayerUiStateLoaded
    }

    private var hasNoVideo: Bool {
        model.state is EpisodePlayerUiStateStopped || loaded?.isAudioOnly == true
    }

    private var isFullScreen: Bool {
        guard let loaded, !loaded.isAudioOnly else { return false }
        return isPhoneOnItsSide || isFullScreenRequested
    }

    private var layout: EpisodeWatchLayout {
        if isFullScreen { return .fullScreen }
        // The fold's place follows the window's size, which is reported a moment after the hinge.
        if fold.isOpen, fold.windowSize != .zero {
            let isUpright = fold.windowSize.height > fold.windowSize.width
            if isUpright { return fold.isHalfOpen ? .duoHalfFolded : .duoPortrait }
            return .duoSplit
        }
        if isPhoneOnItsSide { return .audioLandscape }
        if isRegularDevice {
            guard isTwoPaneWide ?? isLikelyTwoPane else { return .column }
            // Audio only has no video to widen; the choice stays saved, and comes back with the video or the room.
            return loaded?.isTheaterModeEnabled == true && !hasNoVideo ? .theater : .twoPane
        }
        return .narrow
    }

    /// Theater mode's switch, where the page has two columns and a video to widen.
    private var onTheaterModeToggle: (() -> Void)? {
        guard let loaded, !loaded.isAudioOnly, layout == .twoPane || layout == .theater else { return nil }
        return { model.send(EpisodePlayerUiEventOnTheaterModeToggle(isEnabled: !loaded.isTheaterModeEnabled)) }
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

    /// The window of Picture-in-Picture keeps the stage moving while the app is away.
    private func sendVisible() {
        #if os(iOS)
        let isVisible = isAppVisible || pictureInPicture.isActive
        #else
        let isVisible = isAppVisible
        #endif
        model.send(EpisodePlayerUiEventOnVisibleChange(isVisible: isVisible))
    }

    var body: some View {
        let strings = EpisodePlayerText(localization: localization)
        content(strings: strings)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            #if os(iOS)
            .environment(model)
            // Full screen, audio only on its side and a page with no episode loaded have no stage slot: their whole page
            // shrinks instead.
            .onChange(of: loaded == nil || [.fullScreen, .audioLandscape].contains(layout), initial: true) { _, hasNoSlot in
                model.hasStageSlot = !hasNoSlot
            }
            #endif
            .onGeometryChange(for: Bool?.self) { Self.isWideForTwoPanes($0.size) } action: { isTwoPaneWide = $0 }
            .readsReaderFold($fold)
            .environment(\.episodeKeySkip, keySkip)
            .episodePlayerKeys(
                shortcuts: hasTheKeys ? shortcuts : [],
                onPress: press,
                onPercentPress: { percent in
                    model.send(EpisodePlayerUiEventOnShortcutPercentPress(percent: Int32(percent)))
                },
                isEscapeEnabled: isFullScreen,
                onEscape: leavePanelOrFullScreen
            )
            .pageBar { bar in
                bar
                    .navigationTitle(loaded.map(strings.title) ?? "")
                    .inlineNavigationTitle()
                    .toolbar {
                        ToolbarItem(placement: .leadingBar) {
                            Button(action: model.close) {
                                // Labels, not images: the Mac's overflow menu shows their texts.
                                Label(strings.text("close"), systemImage: "chevron.backward")
                            }
                        }
                        #if os(macOS)
                        // The Mac's window carries the player's subtitles and settings, as its toolbar does elsewhere.
                        if let loaded {
                            ToolbarItemGroup(placement: .primaryAction) {
                                Button {
                                    model.send(EpisodePlayerUiEventOnSubtitlesToggle(isEnabled: !loaded.isSubtitlesEnabled))
                                } label: {
                                    Label(
                                        strings.text(loaded.isSubtitlesEnabled ? "hide_subtitles" : "show_subtitles"),
                                        systemImage: loaded.isSubtitlesEnabled ? "captions.bubble.fill" : "captions.bubble"
                                    )
                                }
                                .accessibilityLabel(strings.text(loaded.isSubtitlesEnabled ? "subtitles_on" : "subtitles_off"))
                                .help(strings.text(loaded.isSubtitlesEnabled ? "hide_subtitles" : "show_subtitles"))
                                Button {
                                    model.send(EpisodePlayerUiEventOnSheetOpen(sheet: .settings))
                                } label: {
                                    Label(strings.text("settings"), systemImage: "gearshape")
                                }
                                .help(strings.text("settings"))
                            }
                        }
                        #endif
                    }
            }
            .onChange(of: isFullScreen) { _, isFullScreen in
                if !isFullScreen { isFullScreenPanelOpen = false }
            }
            .onChange(of: isBarHidden, initial: true) { _, isHidden in
                model.setBarHidden(isHidden)
            }
            #if os(iOS)
            .persistentSystemOverlays(isFullScreen ? .hidden : .automatic)
            .statusBarHidden(isFullScreen)
            #else
            // The window left full screen another way (its green button, the system's shortcut): so does the stage.
            // Only the player's window: another window of the app leaving full screen leaves this one as it is.
            .onReceive(NotificationCenter.default.publisher(for: NSWindow.willExitFullScreenNotification)) { notification in
                guard let window = notification.object as? NSWindow, window === NSApplication.shared.mainWindow
                else { return }
                isFullScreenRequested = false
            }
            #endif
            // Turned back upright, the phone leaves the full screen it was turned for.
            .onChange(of: isPhoneOnItsSide) { wasOnItsSide, isOnItsSide in
                if wasOnItsSide, !isOnItsSide { isFullScreenRequested = false }
            }
            // Audio only, or a stopped episode, has no video to fill the screen with, so the video coming back later
            // doesn't jump into it.
            .onChange(of: hasNoVideo) { _, hasNoVideo in
                if hasNoVideo, isFullScreenRequested {
                    isFullScreenRequested = false
                    if isPhoneOnItsSide { PlayerOrientation.request(isLandscape: false) }
                    PlayerOrientation.setWindowFullScreen(false)
                }
            }
            .reportsShown { isShown in
                self.isShown = isShown
                model.send(EpisodePlayerUiEventOnShownChange(isShown: isShown))
                // A screen opened over full screen (the reader, the paywall) shouldn't open on its side.
                if !isShown, isFullScreenRequested {
                    isFullScreenRequested = false
                    PlayerOrientation.request(isLandscape: false)
                    PlayerOrientation.setWindowFullScreen(false)
                }
            }
            .reportsAppVisible { isVisible in
                isAppVisible = isVisible
                sendVisible()
            }
            #if os(iOS)
            // The page's background, under every layout (the phone's and the Duo's draw none of their own): it covers the
            // layer below, which would show the scene again behind the page.
            .background(Color(uiColor: .systemGroupedBackground))
            // The system's Picture-in-Picture window takes its video from here, only while this page is the one shown.
            .background {
                EpisodePictureInPictureLayer(pictureInPicture: pictureInPicture, model: model)
                    .ignoresSafeArea()
            }
            .onChange(of: loaded.map(ObjectIdentifier.init), initial: true) {
                pictureInPicture.update(state: isShown ? loaded : nil, onEvent: model.send)
            }
            .onChange(of: isShown) {
                pictureInPicture.update(state: isShown ? loaded : nil, onEvent: model.send)
            }
            .onChange(of: pictureInPicture.isActive) { sendVisible() }
            #endif
            .sheet(item: sheetBinding, onDismiss: showSpeedPanelIfOpen) { sheet in
                if let loaded {
                    EpisodePlayerSettingsSheet(
                        sheet: sheet,
                        state: loaded,
                        shortcuts: shortcuts,
                        strings: strings,
                        onEvent: model.send
                    )
                }
            }
            // By the stage's top corner, where the gear that leads to it sits; an iPhone shows it as a short sheet.
            .popover(
                isPresented: speedPanelBinding,
                attachmentAnchor: .point(UnitPoint(x: 0.95, y: 0.08)),
                arrowEdge: .top
            ) {
                if let loaded {
                    EpisodeSpeedPanel(state: loaded, strings: strings, onEvent: model.send)
                }
            }
            // A view built while the speed is already open (the model outlives it) shows the panel too.
            .onAppear(perform: showSpeedPanelIfOpen)
            .onChange(of: openSheetKind) { previous, sheet in
                if sheet != .speed {
                    isSpeedPanelShown = false
                } else if previous == nil {
                    isSpeedPanelShown = true
                }
            }
            .seriesCompletedAlert(toShow: celebrationToShow, strings: EpisodesText(localization: localization)) {
                model.send(EpisodePlayerUiEventOnSeriesCompletedShown(episodeCount: Int32($0)))
            }
            .environment(\.isEpisodeRowDialogShown, $isRowDialogShown)
            .environment(\.locale, localization.locale)
            .followingAppLanguage($localization)
    }

    /// Full screen turns an iPhone on its side and leaving it turns the phone upright again; the Mac's window goes full
    /// screen with it; an iPad, which can't be turned, fills its window with the stage.
    private func toggleFullScreen() {
        let isEntering = !isFullScreen
        isFullScreenRequested = isEntering
        PlayerOrientation.request(isLandscape: isEntering)
        PlayerOrientation.setWindowFullScreen(isEntering)
    }

    /// The shortcuts that work in this layout: what the keys do, and what the list and the menu show.
    private var shortcuts: [EpisodePlayerShortcutUiModel] {
        loaded?.supportedShortcuts(hasTheaterMode: onTheaterModeToggle != nil, hasFullScreen: !hasNoVideo) ?? []
    }

    /// Only while the player is the page on screen with nothing over it, so a page, a sheet or a question keeps its keys.
    private var hasTheKeys: Bool {
        isShown && !isRowDialogShown && !isSpeedPanelShown && loaded?.openSheet == nil && celebrationToShow == nil
    }

    /// The shared player does what the key's button does; the full screen, its panel and leaving the page are done here.
    private func press(_ shortcut: EpisodePlayerShortcut, isRepeat: Bool) {
        guard let loaded, !isRepeat || shortcut.isRepeatable else { return }
        if shortcut == .transcript, isFullScreen, loaded.isTranscriptOpen, !isFullScreenPanelOpen {
            // Already open on the page: the panel only has to show it.
            isFullScreenPanelOpen = true
            return
        }
        if let seconds = shortcut.skippedSeconds?.intValue, loaded.canSkip {
            keySkip = EpisodeKeySkip(seconds: seconds, id: (keySkip?.id ?? 0) + 1)
        }
        model.send(EpisodePlayerUiEventOnShortcutPress(shortcut: shortcut, isRepeat: isRepeat))
        switch shortcut {
        case .fullScreen: toggleFullScreen()
        case .transcript where isFullScreen: isFullScreenPanelOpen = !loaded.isTranscriptOpen
        case .minimize: model.close()
        default: break
        }
    }

    /// Escape closes the panel beside the video first, and then leaves the full screen.
    private func leavePanelOrFullScreen() -> Bool {
        guard isFullScreen else { return false }
        if isFullScreenPanelOpen {
            isFullScreenPanelOpen = false
        } else {
            toggleFullScreen()
        }
        return true
    }

    @ViewBuilder
    private func content(strings: EpisodePlayerText) -> some View {
        switch model.state {
        case let loaded as EpisodePlayerUiStateLoaded:
            switch layout {
            case .fullScreen:
                EpisodeWatchFullScreen(
                    state: loaded,
                    strings: strings,
                    onFullScreenToggle: toggleFullScreen,
                    onEvent: model.send,
                    isPanelOpen: $isFullScreenPanelOpen
                )
            case .audioLandscape:
                EpisodeWatchAudioLandscape(state: loaded, strings: strings, onMinimize: model.close, onEvent: model.send)
            case .twoPane:
                EpisodeWatchTwoPanePage(
                    state: loaded,
                    strings: strings,
                    onFullScreenToggle: toggleFullScreen,
                    onTheaterModeToggle: onTheaterModeToggle,
                    onMinimize: model.close,
                    onEvent: model.send
                )
            case .theater:
                EpisodeWatchTheaterPage(
                    state: loaded,
                    strings: strings,
                    onFullScreenToggle: toggleFullScreen,
                    onTheaterModeToggle: onTheaterModeToggle,
                    onMinimize: model.close,
                    onEvent: model.send
                )
            case .column:
                EpisodeWatchColumnPage(
                    state: loaded,
                    strings: strings,
                    onFullScreenToggle: toggleFullScreen,
                    onMinimize: model.close,
                    onEvent: model.send
                )
            case .duoSplit:
                EpisodeWatchDuoSplit(
                    state: loaded,
                    strings: strings,
                    fold: fold,
                    onFullScreenToggle: toggleFullScreen,
                    onMinimize: model.close,
                    onEvent: model.send
                )
            case .duoPortrait, .duoHalfFolded:
                EpisodeWatchDuoColumn(
                    state: loaded,
                    strings: strings,
                    fold: fold,
                    isHalfFolded: layout == .duoHalfFolded,
                    onFullScreenToggle: toggleFullScreen,
                    onMinimize: model.close,
                    onEvent: model.send
                )
            case .narrow:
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

    /// The sheet the ViewModel has open, but the speed, which has its own panel; a swipe down or a tap outside it
    /// dismisses it there.
    private var sheetBinding: Binding<EpisodePlayerSheetKind?> {
        Binding(
            get: { openSheetKind.flatMap { $0 == .speed ? nil : $0 } },
            set: { sheet in
                // The settings sheet leaving for the speed panel isn't a dismissal.
                if sheet == nil, let open = openSheetKind, open != .speed {
                    model.send(EpisodePlayerUiEventOnSheetDismiss.shared)
                }
            }
        )
    }

    private var openSheetKind: EpisodePlayerSheetKind? {
        EpisodePlayerSheetKind(loaded?.openSheet)
    }

    private func showSpeedPanelIfOpen() {
        if openSheetKind == .speed { isSpeedPanelShown = true }
    }

    private var speedPanelBinding: Binding<Bool> {
        Binding(
            get: { isSpeedPanelShown },
            set: { isPresented in
                isSpeedPanelShown = isPresented
                if !isPresented, openSheetKind == .speed {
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
            EpisodeWatchStageSlot(
                state: state,
                strings: strings,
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
                        EpisodeWatchParts(state: state, strings: strings, onEvent: onEvent)
                        EpisodeWatchSeriesCard(state: state, strings: strings, onEvent: onEvent)
                    }
                    .padding(16)
                }
            }
        }
    }
}

/// How the watch page lays itself out for the window and the device.
enum EpisodeWatchLayout {
    case fullScreen
    case audioLandscape
    case narrow
    case column
    case twoPane
    case theater
    case duoSplit
    case duoPortrait
    case duoHalfFolded
}

/// Turns an iPhone to the side for full screen and back upright after it, and takes the Mac's window with the stage.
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

    #if os(macOS)
    /// The window the stage took full screen, the only one it takes out of it again: a window the person had already
    /// made full screen stays so after the stage leaves.
    private static weak var windowTakenFullScreen: NSWindow?
    #endif

    /// The Mac's window follows the stage into full screen and out of it. Nothing elsewhere.
    static func setWindowFullScreen(_ isFullScreen: Bool) {
        #if os(macOS)
        if isFullScreen {
            windowTakenFullScreen = nil
            // The main window holds the player even while a sheet's window has the keyboard.
            guard let window = NSApplication.shared.mainWindow, !window.styleMask.contains(.fullScreen) else { return }
            windowTakenFullScreen = window
            window.toggleFullScreen(nil)
        } else {
            guard let window = windowTakenFullScreen else { return }
            windowTakenFullScreen = nil
            if window.styleMask.contains(.fullScreen) { window.toggleFullScreen(nil) }
        }
        #endif
    }
}
