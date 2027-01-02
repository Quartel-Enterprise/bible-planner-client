import Shared
import SwiftUI
#if os(iOS)
import UIKit
#else
import AppKit
#endif

/// Draws the shared back stack without Compose: each page of `NativeRootState` in a navigation stack, the main route
/// as the tab bar, and the sheet and dialog routes presented over them by their own `NativeSheetScreen`s.
///
/// Over the pages it draws what the Compose root draws over its screens: the snackbar every screen sends its messages
/// to, kept above the tab bar or the screen's bottom bar, and the card that follows the day studies generating in the
/// background.
///
/// The shared `AppBackStack` stays the source of truth: the stack only follows its state, and a back swipe that pops
/// a page tells `NativeRootNavigation`, whose next state then matches the stack again. Each screen keeps its
/// ViewModel until its entry leaves the back stack, as the Compose entry's `ViewModelStore` does.
///
/// On the Mac the page on top of the stack fills the window, without a push animation, and there is no back swipe:
/// each screen's back button, or the app's Back command (Command-[), goes back.
final class NativeRootController: PlatformViewController {
    private let screenFactory: SwiftUINativeScreenFactory
    private let navigation: NativeRootNavigation
    private let session = NativeAppSession()
    #if os(iOS)
    private let stack = UINavigationController()
    /// The minimize the watch page's drag or edge swipe is driving, nil while none is.
    private var minimizeInteraction: EpisodeMinimizeInteraction?
    /// The watch page's own back swipe, which shrinks it into the mini player as the stack's own can't (it only drives
    /// the system's slide).
    /// How far from the leading edge a touch may start and still be the watch page's edge swipe.
    private static let edgeSwipeZone: CGFloat = 24
    private lazy var minimizeEdgePan = UIScreenEdgePanGestureRecognizer(
        target: self,
        action: #selector(handleMinimizeEdgePan(_:))
    )
    /// The room either side of the mini player, where the watch page's minimize lands.
    private var miniPlayerLeading: CGFloat = 0
    private var miniPlayerTrailing: CGFloat = 0
    #else
    /// Holds the view of the page on top, under the overlays.
    private let pagesView = FlippedView()
    /// How many renders' leaving pages still wait for the next turn to leave the window, before their screens are
    /// disposed: a count, since a second render can retire another page before the first one's turn comes.
    private var pendingPageRemovals = 0
    /// The page of the book beside the list. Its view stays in the window as the window narrows and the book becomes a
    /// page of the stack, where only its frame and its bar change.
    private var panePage: NativeRootPageController?
    /// Set while the root lays out, where no render may run (`renderAfterLayout`).
    private var isLayingOut = false
    /// The state that arrived while the root laid out, which the scheduled render draws.
    private var stateAfterLayout: NativeRootState?
    #endif
    private var isRenderScheduled = false
    private var overlays: NativeRootOverlays?
    /// Drags the episode's video, or its docked tab, around the window.
    private lazy var miniPlayerPan = PlatformPanGestureRecognizer(
        target: self,
        action: #selector(handleMiniPlayerPan(_:))
    )
    /// How far the video is dragged from its place, nil while it rests there.
    private var miniPlayerDrag: CGPoint?
    /// The speed it was let go at, until it settles in its new place.
    private var miniPlayerReleaseVelocity: CGPoint?
    #if os(iOS)
    /// The tabs' tab bar once found (`tabBar(in:)`).
    private weak var cachedTabBar: UITabBar?
    #endif
    private let snackbar = NativeRootSnackbarModel()
    /// The first sync after a sign-in, which the snackbar shows between messages.
    private var syncStatus: ViewModelConnection<SyncStatusViewModel>?
    /// The connection's trouble, which takes the sync status's room while there is no sync to tell about.
    private var connectionNotice: ViewModelConnection<ConnectionNoticeViewModel>?
    private var shownSyncStatus: NativeRootSnackbarModel.SyncStatus?
    private var shownConnectionCause: ConnectionFailureCause?
    private var isSessionLost = false
    private var snackbarController: PlatformViewController?
    /// Built with the main page, so a root torn down before its first page never builds the main ViewModel nor
    /// tracks a tab.
    private var tabsModel: NativeRootTabsModel?
    private var tabsController: PlatformViewController?
    private var watches: [any Watch] = []
    private var records: [ObjectIdentifier: RootEntryRecord] = [:]
    /// The tab last reported as shown, so only a change of tab closes the book beside the Books list.
    private var shownTab: RootTab?
    /// Set while a render ends the book beside the list (the window narrowed), whose page then shows at once: the
    /// book was on screen already, so it doesn't slide in again.
    private var endsBookPane = false
    /// How wide the book beside the Books list was last drawn, or nil with none.
    private var listPaneWidth: CGFloat?
    /// The sheet route drawn beside the Profile tab instead of presented over it, and how wide; nil with none.
    private var profilePane: (record: RootEntryRecord, width: CGFloat)?
    /// The pages the stack shows, in order; a back swipe leaves the stack with fewer than these.
    private var pages: [NativeRootPageController] = []
    /// Screens whose entries left while their page may still slide away; disposed once the stack settles.
    private var leavingRecords: [RootEntryRecord] = []
    #if os(iOS)
    private var isDisposalWaitingForTransition = false
    #endif
    private var lastState: NativeRootState?
    private var isWide = false
    /// The share of the width the reader keeps beside its study, nil until the person drags the divider.
    private var savedReadingFraction: CGFloat?
    /// The size the shared root was last told, so a layout pass that changes nothing tells it nothing.
    private var reportedLayout: ReportedLayout?
    private var theme: Theme?
    private var hasForegrounded = false
    private var lifecycleObservers: [NSObjectProtocol] = []
    #if os(macOS)
    private var windowTitleObservation: NSKeyValueObservation?
    private var isWindowTitleRestoreScheduled = false
    #endif

    init(screenFactory: SwiftUINativeScreenFactory) {
        self.screenFactory = screenFactory
        navigation = NativeRootNavigation(
            defaultStudyPaneWidth: Self.defaultStudyPaneWidth,
            screenFactory: screenFactory
        )
        super.init(nibName: nil, bundle: nil)
        #if os(iOS)
        // From the start, so it hears of a keyboard that leaves before the first canvas is made.
        _ = LeavingKeyboard.shared
        #endif
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not supported")
    }

    #if os(macOS)
    override func loadView() {
        view = FlippedView()
    }
    #endif

    override func viewDidLoad() {
        super.viewDidLoad()
        #if os(iOS)
        view.backgroundColor = .systemBackground
        stack.setNavigationBarHidden(true, animated: false)
        stack.delegate = self
        // From the leading edge, as the system's back swipe: the right one in a right-to-left language.
        minimizeEdgePan.edges = view.isRightToLeft ? .right : .left
        minimizeEdgePan.delegate = self
        addChild(stack)
        stack.view.frame = view.bounds
        stack.view.autoresizingMask = [.flexibleWidth, .flexibleHeight]
        view.addSubview(stack.view)
        stack.didMove(toParent: self)
        // Every page draws its own navigation bar, so the stack's is hidden, which also turns its back swipe off. Only
        // once the stack's view is loaded: until then it has no recognizer, and this would set nothing.
        stack.interactivePopGestureRecognizer?.delegate = self
        stack.view.addGestureRecognizer(minimizeEdgePan)
        #else
        pagesView.frame = view.bounds
        pagesView.autoresizingMask = [.width, .height]
        view.addSubview(pagesView)
        #endif
        PhraseDrag.shared.onEnd = { [weak self] in self?.renderAfterLayout() }
        addOverlays()
        observeLifecycle()
        watches = [
            navigation.savedReadingFractionWatcher.observe { [weak self] fraction in
                self?.savedReadingFraction = CGFloat(fraction.floatValue)
                self?.renderLastState()
            },
            session.themeWatcher.observe { [weak self] theme in
                self?.theme = theme
                self?.applyTheme()
            },
            navigation.stateWatcher.observe { [weak self] state in self?.render(state) },
        ]
        if let overlays {
            watches.append(overlays.snackbarWatcher.observe { [weak self] message in self?.snackbar.enqueue(message) })
        }
        observeSyncStatus()
        observeConnectionNotice()
    }

    private func observeSyncStatus() {
        let connection = ViewModelConnection { try NativeViewModels.shared.createSyncStatus() }
        connection.watch { viewModel in
            [viewModel.stateWatcher.observe { [weak self] state in
                self?.shownSyncStatus = NativeRootSnackbarModel.SyncStatus(state.phase)
                self?.updateRootStatus()
            }]
        }
        syncStatus = connection
    }

    private func observeConnectionNotice() {
        let connection = ViewModelConnection { try NativeViewModels.shared.createConnectionNotice() }
        connection.watch { viewModel in
            [viewModel.stateWatcher.observe { [weak self] state in
                self?.shownConnectionCause = state.cause
                self?.isSessionLost = state.isSessionLost
                self?.updateRootStatus()
            }]
        }
        snackbar.onStatusAction = { status in
            let event: any ConnectionNoticeUiEvent = status == .sessionLost
                ? ConnectionNoticeUiEventOnLoginClick.shared
                : ConnectionNoticeUiEventOnUnderstandClick.shared
            connection.viewModel?.onEvent(event: event)
        }
        connectionNotice = connection
        observeConnectionFailures()
    }

    /// Observation tells one change at a time, so each one asks for the next.
    private func observeConnectionFailures() {
        withObservationTracking {
            let isShown = ConnectionFailurePresence.shared.isShown
            connectionNotice?.viewModel?.onEvent(event: ConnectionNoticeUiEventOnFailureScreenChange(isShown: isShown))
        } onChange: { [weak self] in
            Task { @MainActor in
                guard let self, self.connectionNotice != nil else { return }
                self.observeConnectionFailures()
            }
        }
    }

    private func updateRootStatus() {
        let notice: NativeRootSnackbarModel.SyncStatus? = isSessionLost
            ? .sessionLost
            : shownConnectionCause.map { .connection($0) }
        snackbar.setSyncStatus(shownSyncStatus ?? notice)
    }

    #if os(iOS)
    override func viewDidAppear(_ animated: Bool) {
        super.viewDidAppear(animated)
        didAppear()
    }

    override func viewDidLayoutSubviews() {
        super.viewDidLayoutSubviews()
        didLayout()
    }
    #else
    override func viewDidAppear() {
        super.viewDidAppear()
        didAppear()
        windowTitleObservation = view.window?.observe(\.title) { [weak self] _, _ in self?.restoreWindowTitle() }
    }

    override func viewDidLayout() {
        super.viewDidLayout()
        didLayout()
    }
    #endif

    private func didAppear() {
        applyTheme()
        if !hasForegrounded {
            hasForegrounded = true
            session.onForegrounded()
        }
    }

    /// An iPad's sheet shrinks with its window. A Mac sheet keeps its height, so the window must be as tall.
    #if os(iOS)
    private static let wideDialogMinHeight: CGFloat = 480
    #else
    private static let wideDialogMinHeight = SheetDetent.large().height
    #endif

    /// How much the study pane takes until the person drags its divider: 380 points on an iPad and 300 on a Mac, plus
    /// the divider's 20.
    #if os(iOS)
    private static let defaultStudyPaneWidth: Float = 400
    #else
    private static let defaultStudyPaneWidth: Float = 320
    #endif

    private struct ReportedLayout: Equatable {
        let size: CGSize
        let isSplitByHinge: Bool
    }

    private func didLayout() {
        // AndroidRootNavDisplay's rule: wider than 700 points once the horizontal safe area is left out, and on the Mac the
        // tabs' sidebar beside the pages.
        var width = view.bounds.width - view.safeAreaInsets.left - view.safeAreaInsets.right
        #if os(macOS)
        // Only the outermost of nested layouts ends it.
        let wasLayingOut = isLayingOut
        isLayingOut = true
        defer { isLayingOut = wasLayingOut }
        let sidebarInset = pagesSidebarInset
        width -= sidebarInset
        RootSidebar.shared.report(width: sidebarInset)
        layoutPages()
        #endif
        let isSplitByVerticalHinge = view.verticalFoldFrame != nil
        // The two sides of a hinge are two panes even on a window under the usual width.
        let isWide = width > 700 || isSplitByVerticalHinge
        // Wide and tall enough for the day to be a dialog; an iPhone on its side is wide, and too short.
        let fitsWideDialog = isWide && view.bounds.height >= Self.wideDialogMinHeight
        self.isWide = isWide
        let layout = ReportedLayout(
            size: CGSize(width: width, height: view.bounds.height),
            isSplitByHinge: isSplitByVerticalHinge
        )
        if layout != reportedLayout {
            reportedLayout = layout
            navigation.onLayoutChange(
                width: Float(width),
                height: Float(layout.size.height),
                isWide: isWide,
                fitsWideDialog: fitsWideDialog,
                isSplitByVerticalHinge: layout.isSplitByHinge
            )
        }
        // A window that crosses the width where a book shows beside the list, or resizes with one there, lays its
        // pages out again.
        if let lastState {
            let bookWidth = itemBesideList(in: lastState)?.width
            let profileWidth = screenBesideProfile(in: lastState)?.width
            if bookWidth != listPaneWidth || profileWidth != profilePane?.width {
                #if os(iOS)
                render(lastState)
                #else
                if (bookWidth == nil) == (listPaneWidth == nil), (profileWidth == nil) == (profilePane == nil) {
                    // Only wider or narrower, which `layoutPages` already drew.
                    listPaneWidth = bookWidth
                    if let profileWidth {
                        profilePane?.width = profileWidth
                    }
                } else {
                    renderAfterLayout()
                }
                #endif
            }
        }
        // After the width class, so a rotation places the card for the new one at once.
        layoutOverlays()
    }

    /// Draws the last state again on the next turn. On a Mac a render in a layout pass changes the window's toolbar there (a
    /// book joining or leaving the list beside it), which AppKit answers with an exception.
    private func renderAfterLayout() {
        guard !isRenderScheduled else { return }
        isRenderScheduled = true
        DispatchQueue.main.async { [weak self] in
            guard let self else { return }
            isRenderScheduled = false
            renderLastState()
        }
    }

    /// Ends the root: stops following the back stack and clears every screen and ViewModel it kept.
    func dispose() {
        watches.forEach { $0.cancel() }
        watches = []
        lifecycleObservers.forEach { NotificationCenter.default.removeObserver($0) }
        lifecycleObservers = []
        records.values.forEach { $0.screen?.dispose() }
        records = [:]
        leavingRecords.forEach { $0.screen?.dispose() }
        leavingRecords = []
        tabsModel?.clear()
        tabsModel = nil
        snackbar.clear()
        syncStatus?.clear()
        syncStatus = nil
        connectionNotice?.clear()
        connectionNotice = nil
        overlays?.dispose()
        overlays = nil
        ListSidePane.shared.closeOpenItem = nil
        ListSidePane.shared.openItemId = nil
        ListSidePane.shared.shownBookId = nil
        ListSidePane.shared.shownSeriesId = nil
        ProfileSidePane.shared.closeOpenPane = nil
        ProfileSidePane.shared.openKind = nil
        navigation.dispose()
        session.clear()
        #if os(macOS)
        windowTitleObservation = nil
        // A render still scheduled has nothing left to draw.
        stateAfterLayout = nil
        lastState = nil
        #endif
    }

    // MARK: Rendering

    private func renderLastState() {
        #if os(iOS)
        let latest = lastState
        #else
        // The one that waits for the layout to end is newer, and a render drops it.
        let latest = stateAfterLayout ?? lastState
        #endif
        if let latest {
            render(latest)
        }
    }

    private func render(_ state: NativeRootState) {
        #if os(macOS)
        // The layout that reports a new width class gets its state back at once.
        if isLayingOut {
            stateAfterLayout = state
            renderAfterLayout()
            return
        }
        stateAfterLayout = nil
        #endif
        lastState = state
        let entries = state.pages.flatMap { page in [page.main, page.detail, page.panel].compactMap { $0 } } +
            state.overlays.map { $0.entry }
        let leaving = retireRecords(keeping: entries)
        // Before the new records, which are handed the width as they are built.
        records.values.forEach { $0.updateWideLayout(isWide: state.isWideLayout(entry: $0.entry)) }
        entries.forEach { entry in
            record(for: entry, isWide: state.isWideLayout(entry: entry))
                .updateStudyPaneSupport(state.studyPaneSupport)
        }
        renderPages(state)
        // The page on top decides how high the snackbar and the card sit.
        view.invalidateLayout()
        // After the pages, so a leaving page waits for their transition, and before the overlays, so a sheet that
        // replaces another one is presented once the leaving one started sliding away, not over it, where the leaving
        // sheet's dismissal (from its presenting controller) would take the new one with it.
        leaving.forEach(retire)
        renderOverlays(state.overlays)
    }

    private func record(for entry: NativeRootEntry, isWide: Bool) -> RootEntryRecord {
        let id = ObjectIdentifier(entry)
        if let record = records[id] { return record }
        let record = RootEntryRecord(entry: entry, isWide: isWide)
        record.onBottomOverlayHeightChange = { [weak self] in self?.view.invalidateLayout() }
        if record.screen == nil, !entry.isMain {
            dlog("No SwiftUI screen for \(entry.routeName) yet", tag: "NATIVE_ROOT")
        }
        records[id] = record
        return record
    }

    /// Drops the records of the entries that left the back stack and returns them.
    private func retireRecords(keeping entries: [NativeRootEntry]) -> [RootEntryRecord] {
        let keptIds = Set(entries.map { ObjectIdentifier($0) })
        let leaving = records.filter { !keptIds.contains($0.key) }.map(\.value)
        leaving.forEach { records[ObjectIdentifier($0.entry)] = nil }
        return leaving
    }

    private func retire(_ record: RootEntryRecord) {
        guard let screen = record.screen else { return }
        switch screen {
        case let sheet as NativeSheetScreen:
            // Its dispose also dismisses the sheet, which slides away on its own.
            sheet.dispose()
        case is WideDialogScreen where record.isSheetPresented:
            screen.dispose()
        case let player as NativeListeningPlayerScreen:
            player.dismissSheet { [weak self] in
                self?.unembed(player.viewController)
                player.dispose()
            }
        default:
            leavingRecords.append(record)
            disposeLeavingRecordsIfSettled()
        }
    }

    /// Every page the root keeps: the stack's, and on the Mac the one of the book beside the list.
    private var drawnPages: [NativeRootPageController] {
        #if os(iOS)
        pages
        #else
        pages + [panePage].compactMap { $0 }
        #endif
    }

    private func renderPages(_ state: NativeRootState) {
        var newPages: [NativeRootPageController] = []
        let previousPages = drawnPages
        #if os(macOS)
        var newPanePage: NativeRootPageController?
        #endif
        let bookBeside = itemBesideList(in: state)
        endsBookPane = listPaneWidth != nil && bookBeside == nil
        // Before the pages take their screens, so a book knows where it is drawn on its first frame.
        tellBooksAboutPane(bookBeside, in: state)
        tellProfileAboutPane(screenBesideProfile(in: state))
        for page in state.pages {
            guard let main = records[ObjectIdentifier(page.main)] else { continue }
            // A narrowed window draws the dialog as a page again.
            if main.isSheetPresented, let dialog = main.screen as? WideDialogScreen {
                // What is open over it would go with it, so it steps aside first and is presented again.
                stepAside(state.overlays[...])
                main.isSheetPresented = false
                dialog.dismissDialog()
            }
            let isBesideList = bookBeside?.record === main
            #if os(iOS)
            // The book beside the Books list is drawn on the main page, not as a page of its own.
            if isBesideList { continue }
            let trailingPane = main.entry.isMain ? (bookBeside ?? profilePane) : nil
            #else
            /*
             * Why: the book keeps a page of its own, drawn over the room the main page leaves it. Moving its view between
             * two pages takes it out of the window and back, which crashes AppKit once it fed the toolbar (`PageCover`).
             */
            let trailingPane = main.entry.isMain ? profilePane : nil
            #endif
            // Found by its entry, not its index, so a page keeps its controller when a page below it leaves.
            let pageController = previousPages.first { $0.main === main } ?? makePage(main: main)
            pageController.update(
                detail: page.detail.flatMap { records[ObjectIdentifier($0)] },
                panel: page.panel.flatMap { records[ObjectIdentifier($0)] },
                trailingPane: trailingPane?.record,
                trailingPaneWidth: trailingPane?.width ?? (main.entry.isMain ? bookBeside?.width : nil) ?? 0,
                isPanelBeside: state.isSelectionBeside,
                savedReadingFraction: savedReadingFraction
            )
            #if os(macOS)
            if isBesideList {
                newPanePage = pageController
                continue
            }
            #endif
            newPages.append(pageController)
        }
        #if os(iOS)
        show(newPages)
        #else
        show(newPages, panePage: newPanePage)
        #endif
    }

    /// How wide a book, a series or a profile screen beside its list is in the window as it is now, or nil where it
    /// doesn't fit.
    private var sidePaneWidth: CGFloat? {
        ListSidePane.paneWidth(windowSize: view.bounds.size, sidebarWidth: sidebarWidth)
    }

    /// The book opened from the Books list, or the series opened from the Episodes list, when the window is wide
    /// enough to show it beside the list: the route right above the main one. Only those two lists open it there,
    /// and a tab switch pops it; the tab on screen is not asked, or the item would slide over the next tab as a page
    /// for the moment its pop takes to arrive. The shared back stack keeps it as any other page, as the Android and
    /// web hosts do; only where it is drawn changes.
    private func itemBesideList(in state: NativeRootState) -> (record: RootEntryRecord, width: CGFloat)? {
        guard let width = sidePaneWidth,
              state.pages.count >= 2, state.pages[0].main.isMain
        else { return nil }
        let page = state.pages[1]
        // Found by its screen, not by its route's class name, which Swift only gets for the logs.
        guard page.detail == nil, page.panel == nil,
              let record = records[ObjectIdentifier(page.main)], record.screen is BesideListScreen
        else { return nil }
        return (record, width)
    }

    /// The list closes the open book before it opens another, and every book screen learns
    /// whether it is the one beside the list, so it closes with an X there and goes back anywhere else.
    private func tellBooksAboutPane(_ bookBeside: (record: RootEntryRecord, width: CGFloat)?, in state: NativeRootState) {
        ListSidePane.shared.closeOpenItem = bookBeside.map { book in { book.record.entry.popRoute() } }
        ListSidePane.shared.openItemId = (bookBeside?.record.screen as? BesideListScreen)?.listItemId
        let shownBookId = (bookBeside?.record.screen as? SwiftUIBookDetailsScreen)?.listItemId
        // Only on a change: every render passes here, and each write redraws the observing list.
        if ListSidePane.shared.shownBookId != shownBookId {
            ListSidePane.shared.shownBookId = shownBookId
        }
        let shownSeriesId = (bookBeside?.record.screen as? SwiftUIEpisodeSeriesScreen)?.listItemId
        if ListSidePane.shared.shownSeriesId != shownSeriesId {
            ListSidePane.shared.shownSeriesId = shownSeriesId
        }
        for record in records.values {
            (record.screen as? BesideListScreen)?.setBesideList(record === bookBeside?.record)
        }
        listPaneWidth = bookBeside?.width
    }

    /// The profile's screen (the theme, the language, the study suggestion, the watch's code, the account details) that
    /// a wide window draws beside the Profile tab, as the system's Settings do, instead of presenting it as a sheet:
    /// the sheet route on top while the Profile tab is the page on screen. The shared back stack keeps it as the sheet
    /// route it is; only where it is drawn changes. A sheet already presented stays one when the window widens, since a
    /// sheet can't join a page while it slides away; one beside the profile becomes a sheet when the window narrows.
    private func screenBesideProfile(in state: NativeRootState) -> (record: RootEntryRecord, width: CGFloat)? {
        guard state.pages.count == 1, state.pages[0].main.isMain,
              let width = sidePaneWidth
        else { return nil }
        let shown = state.overlays.filter { $0.isShown }
        // The first one shown: an alert or a sheet it opens later is presented over the window, as over any screen.
        guard let overlay = shown.first, let record = records[ObjectIdentifier(overlay.entry)],
              let sheet = record.screen as? SwiftUISheetScreen, sheet.profilePaneKind != nil,
              !record.isSheetPresented,
              // Only the Profile tab opens one beside it. One already there stays until the pop a change of tab asked
              // for arrives, or it would slide over the next tab as a sheet for that moment.
              shownTab == .profile || record === profilePane?.record
        else { return nil }
        return (record, width)
    }

    /// The profile marks the row whose screen is beside it and closes that screen before it opens another.
    private func tellProfileAboutPane(_ pane: (record: RootEntryRecord, width: CGFloat)?) {
        if profilePane?.record !== pane?.record {
            if let leaving = profilePane?.record {
                (leaving.screen as? SwiftUISheetScreen)?.setShownInPane(false, popRoute: leaving.entry.popRoute)
            }
            if let arriving = pane?.record {
                (arriving.screen as? SwiftUISheetScreen)?.setShownInPane(true, popRoute: arriving.entry.popRoute)
            }
        }
        profilePane = pane
        let openKind = (pane?.record.screen as? SwiftUISheetScreen)?.profilePaneKind
        // Only on a change: every render passes here, and each write redraws the observing profile.
        if ProfileSidePane.shared.openKind != openKind {
            ProfileSidePane.shared.openKind = openKind
        }
        ProfileSidePane.shared.closeOpenPane = pane.map { pane in { [weak self] in self?.closeProfilePane(pane.record) } }
    }

    private func closeProfilePane(_ record: RootEntryRecord) {
        (record.screen as? SwiftUISheetScreen)?.closeFromPane(popRoute: record.entry.popRoute)
    }

    #if os(iOS)
    private func show(_ newPages: [NativeRootPageController]) {
        let isUnchanged = newPages.count == stack.viewControllers.count &&
            zip(newPages, stack.viewControllers).allSatisfy { $0 === $1 }
        pages = newPages
        guard !isUnchanged else { return }
        // A page whose screen now sits beside the page below it (a study joining its day as the window widens) would
        // slide away empty, so it leaves at once.
        let leavingPages = stack.viewControllers.compactMap { $0 as? NativeRootPageController }
            .filter { leavingPage in !newPages.contains { $0 === leavingPage } }
        let joinsPageBelow = leavingPages.contains { leavingPage in
            newPages.contains { $0.shows(leavingPage.main) }
        }
        // A page the widened window now draws as a dialog leaves at once, under the dialog sliding in.
        let becomesDialog = leavingPages.contains { $0.main.screen is WideDialogScreen && isOverlay($0.main) }
        let isAnimated = view.window != nil && !stack.viewControllers.isEmpty && !joinsPageBelow && !endsBookPane &&
            !becomesDialog
        stack.setViewControllers(newPages, animated: isAnimated)
        if !isAnimated {
            disposeLeavingRecordsIfSettled()
        }
    }

    #else
    /// Only the page on top shows, beside the tabs' sidebar, which stays as on a Mac's split view, so only its screens
    /// hand their title and toolbar to the window. The pages under it stay in the window, covered (`PageCover`), and
    /// only a page that left the stack leaves the window. The book beside the list is on screen with the tabs, and
    /// covered with them.
    private func show(_ newPages: [NativeRootPageController], panePage newPanePage: NativeRootPageController?) {
        let previousPages = drawnPages
        pages = newPages
        panePage = newPanePage
        let keptPages = drawnPages
        let top = newPages.last
        let leavingPages = previousPages.filter { page in !keptPages.contains { $0 === page } }
        leavingPages.forEach { $0.setCovered(true, isHidden: true) }
        let isMainCovered = top?.main.entry.isMain != true
        if let tabsModel, tabsModel.isCovered != isMainCovered {
            tabsModel.isCovered = isMainCovered
        }
        for page in newPages where page !== top {
            // The tabs keep their sidebar on screen; their content hides under the page (`isPageCovered`).
            page.setCovered(true, isHidden: !page.main.entry.isMain)
        }
        // Before the page on top takes the bar, or leaves it to the list the book now sits beside.
        newPanePage?.setCovered(isMainCovered, isHidden: isMainCovered, isBarSuppressed: true)
        if let top {
            if top.parent !== self {
                // Under the book beside the list when the tabs show for the first time after it.
                let panePageView = top.main.entry.isMain && newPanePage?.parent === self ? newPanePage?.view : nil
                embed(top, in: pagesView, below: panePageView)
            }
            top.setCovered(false, isHidden: false)
            top.windowTitle?.onChange = { [weak self] in self?.restoreWindowTitle() }
            restoreWindowTitle()
        }
        // Only once the tabs under it are in the window, so it lands over them.
        if let newPanePage, newPanePage.parent !== self, !isMainCovered {
            embed(newPanePage, in: pagesView)
        }
        layoutPages()
        /*
         * Why: SwiftUI updates the window's toolbar from every hosting view in it, hidden or not, and one that fed it,
         * left the window and came back crashes AppKit. A page that leaves goes on the next turn, once the page on top
         * put its items in the bar, and the screens that left are disposed after it.
         */
        guard !leavingPages.isEmpty else {
            // A screen that left without its page (a study no longer beside its reader) is out of the window already.
            disposeLeavingRecordsIfSettled()
            return
        }
        pendingPageRemovals += 1
        DispatchQueue.main.async { [weak self] in
            guard let self else { return }
            let keptPages = self.drawnPages
            for page in leavingPages where page.parent === self && !keptPages.contains(where: { $0 === page }) {
                self.unembed(page)
            }
            self.pendingPageRemovals -= 1
            self.disposeLeavingRecordsIfSettled()
        }
    }

    /// Puts the title of the page on top, or of the tab on screen, back when the window has another one. SwiftUI
    /// remembers the title of a `.sheet` that closed through its own buttons, and gives it to the window over the title
    /// of every page that opens after it. On the next turn, since SwiftUI sets a title in a few steps.
    private func restoreWindowTitle() {
        guard !isWindowTitleRestoreScheduled else { return }
        isWindowTitleRestoreScheduled = true
        DispatchQueue.main.async { [weak self] in
            guard let self else { return }
            isWindowTitleRestoreScheduled = false
            guard let top = pages.last, let window = view.window,
                  let title = (top.main.entry.isMain ? tabsModel?.shownWindowTitle : top.windowTitle)?.text,
                  window.title != title
            else { return }
            window.title = title
        }
    }

    /// The tabs fill the window; a page above them takes the room beside their sidebar, all of it once it's hidden. The
    /// book beside the list takes the trailing side, over the room the tabs leave it.
    private func layoutPages() {
        let bounds = pagesView.bounds
        let inset = pagesSidebarInset
        // Of the window as it is now: the render that adds or ends the pane comes after this layout.
        let paneWidth = sidePaneWidth
        for page in drawnPages {
            guard !page.main.entry.isMain else {
                page.view.frame = bounds
                if panePage != nil {
                    page.setTrailingPaneWidth(paneWidth ?? 0)
                } else if profilePane != nil {
                    // Why: the profile screen sits in the tabs' page and can't fill the window as the book's page does,
                    // so it keeps half of it until the next render presents it as a sheet, not a pane without room.
                    page.setTrailingPaneWidth(paneWidth ?? (bounds.width / 2).rounded())
                }
                continue
            }
            if page === panePage, let paneWidth {
                page.view.frame = CGRect(
                    x: view.isRightToLeft ? 0 : bounds.width - paneWidth,
                    y: 0,
                    width: paneWidth,
                    height: bounds.height
                )
                continue
            }
            page.view.frame = CGRect(
                x: view.isRightToLeft ? 0 : inset,
                y: 0,
                width: max(bounds.width - inset, 0),
                height: bounds.height
            )
        }
    }

    /// How far the tabs' sidebar covers the leading side of the window while the tabs are on the stack, measured where
    /// the tab's content starts, so a hidden sidebar gives the pages the whole window.
    private var pagesSidebarInset: CGFloat {
        guard pages.first?.main.entry.isMain == true else { return 0 }
        return tabsModel?.sidebarWidth(inWindowWidth: view.bounds.width, isRightToLeft: view.isRightToLeft) ?? 0
    }

    /// Pops every page over the tabs, for a click on a tab in the sidebar beside them.
    private func showTabs() {
        guard let lastState else { return }
        /*
         * Why: a page can hold several routes (the reader's selection panel, the study beside it), and one back pops
         * only the panel, so counting pages would leave the reader up. Each route pops only while it is on top, from
         * the top down: a second click before the state arrives, or the screen a study companion took with it, pops
         * nothing more. The book beside the Books list is drawn with the tabs, so it stays.
         */
        let bookBeside = itemBesideList(in: lastState)?.record.entry
        var leaving = lastState.pages.dropFirst().filter { $0.main !== bookBeside }
            .flatMap { [$0.main, $0.detail, $0.panel].compactMap { $0 } }
        // The day under those pages is a dialog, which would otherwise come back over the tabs.
        leaving += lastState.overlays.map(\.entry)
            .filter { records[ObjectIdentifier($0)]?.screen is WideDialogScreen }
        for entry in lastState.entries.reversed() where leaving.contains(where: { $0 === entry }) {
            entry.popRoute()
        }
    }
    #endif

    private func makeTabsController() -> PlatformViewController {
        if let tabsController { return tabsController }
        let model = NativeRootTabsModel(screenFactory: screenFactory) { [weak self] tab in
            // A book beside the Books list leaves with its tab, or it would show beside the other tabs. Only on a
            // change of tab: the model also reports the tab it starts on, with a restored book already there.
            if let shownTab = self?.shownTab, shownTab != tab {
                ListSidePane.shared.closeOpenItem?()
                // So does the screen beside the profile.
                ProfileSidePane.shared.closeOpenPane?()
            }
            self?.shownTab = tab
            self?.navigation.onTabSelected(tab: tab.destination)
        }
        model.onBottomInsetChange = { [weak self] in self?.view.invalidateLayout() }
        model.miniPlayer = (overlays?.miniPlayer as? SwiftUIListeningMiniPlayerScreen)?.model
        #if os(macOS)
        model.onSelectWhileCovered = { [weak self] in self?.showTabs() }
        model.onWindowTitleChange = { [weak self] in self?.restoreWindowTitle() }
        #endif
        let controller = PlatformHostingController(rootView: NativeRootTabsView(model: model))
        tabsModel = model
        tabsController = controller
        return controller
    }

    private func makePage(main: RootEntryRecord) -> NativeRootPageController {
        let content: PlatformViewController?
        if main.entry.isMain {
            content = makeTabsController()
        } else if main.screen == nil {
            let entry = main.entry
            content = PlatformHostingController(rootView: UnsupportedRouteView(close: entry.popRoute))
        } else {
            content = nil
        }
        let page = NativeRootPageController(
            main: main,
            content: content,
            readingFraction: { [navigation] savedFraction, width in
                CGFloat(navigation.getReadingFraction(
                    savedFraction: savedFraction.map { KotlinFloat(float: Float($0)) },
                    windowWidth: Float(width)
                ))
            },
            // The page keeps the share itself, and the saved one's watcher hands it to the other pages.
            onReadingFractionCommit: { [weak self] fraction in
                self?.savedReadingFraction = fraction
                self?.navigation.onReadingFractionCommit(fraction: Float(fraction))
            }
        )
        #if os(iOS)
        (main.screen as? EpisodeMinimizingScreen)?.onMinimizeDrag = { [weak self, weak page] drag in
            guard let self, let page else { return false }
            return handleMinimizeDrag(drag, on: page)
        }
        #endif
        return page
    }

    /// Presents each sheet while only overlays are above it, and has it step aside while a page is; the listening
    /// player presents its own sheet from a point-sized view.
    private func renderOverlays(_ overlays: [RootOverlay<NativeRootEntry>]) {
        for (index, overlay) in overlays.enumerated() {
            guard let record = records[ObjectIdentifier(overlay.entry)], let screen = record.screen else { continue }
            switch screen {
            case let sheet as NativeSheetScreen:
                // Drawn beside the Profile tab by its page, not presented.
                if record === profilePane?.record { continue }
                if overlay.isShown, !record.isSheetPresented {
                    record.isSheetPresented = true
                    let entry = record.entry
                    sheet.present(host: self, popRoute: entry.popRoute)
                } else if !overlay.isShown, record.isSheetPresented {
                    record.isSheetPresented = false
                    sheet.dismissSheet()
                }
            case let player as NativeListeningPlayerScreen:
                let controller = player.viewController
                if controller.parent == nil {
                    // It presents its sheet once its view is on screen, unless asked to step aside first.
                    controller.view.frame = CGRect(x: 0, y: 0, width: 1, height: 1)
                    #if os(iOS)
                    controller.view.isUserInteractionEnabled = false
                    #endif
                    embed(controller)
                    record.isSheetPresented = true
                }
                // Steps aside under a page pushed over it and comes back, as `SheetExitAnimationEffect` has it.
                if overlay.isShown, !record.isSheetPresented {
                    record.isSheetPresented = true
                    player.presentSheet()
                } else if !overlay.isShown, record.isSheetPresented {
                    record.isSheetPresented = false
                    player.dismissSheet {}
                }
            case let dialog as WideDialogScreen:
                dialog.releasePage()
                if overlay.isShown, !record.isSheetPresented {
                    // What a widened window already shows over the day steps aside, to be presented over it again.
                    stepAside(overlays.dropFirst(index + 1))
                    record.isSheetPresented = true
                    dialog.presentDialog(host: self, popRoute: record.entry.popRoute)
                } else if !overlay.isShown, record.isSheetPresented {
                    record.isSheetPresented = false
                    dialog.dismissDialog()
                }
            default:
                continue
            }
        }
    }

    private func stepAside(_ overlays: ArraySlice<RootOverlay<NativeRootEntry>>) {
        for overlay in overlays {
            guard let record = records[ObjectIdentifier(overlay.entry)], record.isSheetPresented,
                  let sheet = record.screen as? NativeSheetScreen
            else { continue }
            record.isSheetPresented = false
            sheet.dismissSheet()
        }
    }

    /// Whether the root draws this entry over the pages.
    private func isOverlay(_ record: RootEntryRecord) -> Bool {
        lastState?.overlays.contains { $0.entry === record.entry } == true
    }

    private func disposeLeavingRecordsIfSettled() {
        #if os(iOS)
        /*
         * Why: after a custom pop (the watch page minimizing from its chevron) UIKit reports the page shown while the
         * transition's coordinator is still set, and nothing calls here again: the leaving screen stayed, and its
         * ViewModel kept the mini player hidden. So the disposal waits for the transition's real end.
         */
        if let coordinator = stack.transitionCoordinator {
            // One wait per transition, however many times a pop and its didShow ask during it.
            guard !isDisposalWaitingForTransition else { return }
            isDisposalWaitingForTransition = true
            coordinator.animate(alongsideTransition: nil) { [weak self] _ in
                DispatchQueue.main.async {
                    self?.isDisposalWaitingForTransition = false
                    self?.disposeLeavingRecordsIfSettled()
                }
            }
            return
        }
        #else
        // The leaving page's screens stay until it's out of the window (`show`).
        guard pendingPageRemovals == 0 else { return }
        #endif
        let leaving = leavingRecords
        leavingRecords = []
        leaving.forEach { $0.screen?.dispose() }
    }

    // MARK: Overlays

    /// The card and the snackbar sit over the pages, under the sheets the root presents, as in the Compose root. Each
    /// view only takes the room its content reports, so the screens below keep their taps.
    private func addOverlays() {
        let overlays = NativeRootOverlays(screenFactory: screenFactory) { [weak self] in
            self?.view.invalidateLayout()
        }
        self.overlays = overlays
        embedOverlay(overlays.miniPlayer.viewController)
        overlays.miniPlayer.viewController.view.addGestureRecognizer(miniPlayerPan)
        (overlays.miniPlayer as? SwiftUIListeningMiniPlayerScreen)?.model.onEpisodePlacementChange = { [weak self] in
            self?.settleMiniPlayer()
        }
        embedOverlay(overlays.card.viewController)
        snackbar.onLayoutChange = { [weak self] in self?.view.invalidateLayout() }
        let snackbarController = PlatformHostingController(rootView: NativeRootSnackbarView(model: snackbar))
        #if os(iOS)
        snackbarController.view.backgroundColor = .clear
        #endif
        snackbarController.safeAreaRegions = []
        embedOverlay(snackbarController)
        self.snackbarController = snackbarController
    }

    private func embedOverlay(_ controller: PlatformViewController) {
        controller.view.isHidden = true
        embed(controller)
    }

    /// How far from the bottom edge the snackbar and the narrow card stay: above the tab bar on the main page, above
    /// the bar of the screen on top (the reader's, the chat's composer), and above the home indicator.
    private var overlayBottomInset: CGFloat {
        let covered: CGFloat
        if let top = pages.last {
            covered = top.main.entry.isMain ? tabsBottomInset : top.bottomOverlayHeight
        } else {
            covered = 0
        }
        return max(view.safeAreaInsets.bottom, covered)
    }

    /// The Mac's tab sidebar, which stays beside the Books list when a book opens beside it; zero on iOS. The
    /// sidebar's usual width, not a measure: the tabs report their content's width, which a readable column or a
    /// tab not shown yet makes narrower than the room beside the sidebar.
    private var sidebarWidth: CGFloat {
        #if os(iOS)
        0
        #else
        ListSidePane.usualSidebarWidth
        #endif
    }

    /// How far the Mac's tab sidebar covers the leading side of the main page, so the overlays stay beside it.
    private var overlayLeadingInset: CGFloat {
        #if os(macOS)
        // A page sits beside the sidebar too.
        if let top = pages.last, !top.main.entry.isMain {
            return pagesSidebarInset
        }
        #endif
        guard let top = pages.last, top.main.entry.isMain, let contentWidth = tabsModel?.contentWidth else { return 0 }
        let safeArea = view.safeAreaInsets
        // A book beside the Books list narrows the tab view, which is not the sidebar growing.
        let paneWidth = listPaneWidth ?? profilePane?.width ?? 0
        return max(0, view.bounds.width - paneWidth - safeArea.left - safeArea.right - contentWidth)
    }

    /// The mini player's card with the room either side of it, which `ListeningMiniPlayer` leaves.
    private static let miniPlayerMaxWidth: CGFloat = 672

    /// Lays out the mini player and returns how far from the bottom edge the overlays above it go. It rests on the tab
    /// bar over the tabs, and on the window's bottom edge under any other page, which is laid out above it; the tabs
    /// and that page get its height as safe area, so their lists and bottom controls end above it. The ViewModel hides it
    /// while a reader, which draws its own, shows. Only as wide as its card, so the taps beside it on a
    /// wide window reach the page.
    private func layoutMiniPlayer(
        _ overlays: NativeRootOverlays,
        leading: CGFloat,
        trailing: CGFloat,
        bottomInset: CGFloat
    ) -> CGFloat {
        let bounds = view.bounds
        #if os(iOS)
        miniPlayerLeading = leading
        miniPlayerTrailing = trailing
        #endif
        let miniPlayerView: PlatformView = overlays.miniPlayer.viewController.view
        let miniPlayerHost = overlays.miniPlayerHost
        let top = pages.last
        let miniPlayerScreen = overlays.miniPlayer as? SwiftUIListeningMiniPlayerScreen
        let isMainOnTop = top?.main.entry.isMain ?? true
        let isEpisode = miniPlayerScreen?.model.shownKind == .episode
        // Over the tabs the tab bar's accessory shows a chapter where the system supports one, and keeps the tabs clear
        // of it; an episode's video floats over them as over any page.
        #if os(iOS)
        let isInTabBar = isMainOnTop && ListeningMiniPlayerTabAccessory.isSupported && !isEpisode
        #else
        let isInTabBar = false
        #endif
        // Stepping aside lets the card slide away, so it slides in again once it shows instead of snapping in.
        miniPlayerScreen?.setSuppressed(isInTabBar)
        let isShown = miniPlayerHost.isHosted && !isInTabBar
        miniPlayerView.isHidden = !isShown
        miniPlayerPan.isEnabled = isShown && isEpisode
        let placement = isEpisode ? miniPlayerScreen?.model.episodePlacement : nil
        // The episode's video only keeps the pages' bottom clear where it covers it: in a bottom corner, not docked.
        let coversBottom = placement.map { !$0.corner.isTop && !$0.isDocked } ?? true
        let height = isShown && coversBottom ? CGFloat(miniPlayerHost.heightPoints) : 0
        tabsModel?.setMiniPlayerInset(isMainOnTop ? height : 0)
        for page in pages {
            let isTop = page === top
            page.setMiniPlayerInset(main: isTop && !isMainOnTop ? height : 0, trailing: isTop ? height : 0)
        }
        #if os(macOS)
        panePage?.setMiniPlayerInset(main: isMainOnTop ? height : 0, trailing: 0)
        #endif
        let base = miniPlayerBase(isMainOnTop: isMainOnTop)
        // Sized even while hidden, so the card is measured at its width before it shows. At least a point until SwiftUI
        // reports its height, so the hosted view is laid out to measure.
        let frameHeight = max(CGFloat(miniPlayerHost.heightPoints), 1)
        if isEpisode {
            let area = episodeVideoArea(leading: leading, trailing: trailing, isMainOnTop: isMainOnTop)
            var frame = episodeFrame(in: area, placement: placement, frameHeight: frameHeight)
            if let drag = miniPlayerDrag {
                frame = frame.offsetBy(dx: drag.x, dy: drag.y)
            }
            miniPlayerView.frame = frame
        } else {
            let horizontal = miniPlayerHorizontalFrame(leading: leading, trailing: trailing)
            miniPlayerView.frame = CGRect(
                x: horizontal.x,
                y: bounds.height - base - frameHeight,
                width: horizontal.width,
                height: frameHeight
            )
        }
        guard isShown else { return bottomInset }
        return max(bottomInset, base + height)
    }

    /// The room the episode's video may use: inside the window's safe area and beside the Mac's sidebar, and above the
    /// tab bar over the tabs or the window's bottom edge under any other page (`miniPlayerBase`), so it never covers
    /// the navigation.
    private func episodeVideoArea(leading: CGFloat, trailing: CGFloat, isMainOnTop: Bool) -> CGRect {
        var top = view.safeAreaInsets.top
        #if os(iOS)
        // An iPad's tab bar floats at the top of the tabs, which the video keeps clear of too.
        if isMainOnTop, let bar = shownTabBarFrame, bar.midY < view.bounds.midY {
            top = max(top, bar.maxY)
        }
        #endif
        let bottom = view.bounds.height - miniPlayerBase(isMainOnTop: isMainOnTop)
        return CGRect(
            x: leading,
            y: top,
            width: max(view.bounds.width - leading - trailing, 0),
            height: max(bottom - top, 0)
        )
    }

    /// The episode's video in its corner of the room, with the room under it the card keeps
    /// (`ListeningMiniPlayerOverlayView.bottomPadding`). Start and end follow the language, so the end is the left
    /// side in a right-to-left one.
    private func episodeVideoRect(in area: CGRect, corner: EpisodeMiniPlayerCorner) -> CGRect {
        let width = EpisodeMiniPlayer.videoWidth(availableWidth: area.width)
        let height = EpisodeMiniPlayer.videoHeight(width: width)
        let margin = EpisodeMiniPlayer.trailingMargin
        let gap = ListeningMiniPlayerOverlayView.bottomPadding
        let isLeft = corner.isStart != view.isRightToLeft
        return CGRect(
            x: isLeft ? area.minX + margin : area.maxX - margin - width,
            y: corner.isTop ? area.minY + gap : area.maxY - gap - height,
            width: width,
            height: height
        )
    }

    /// The card's frame: the video with the room under it, or, docked, its tab on the side's edge as high as the video.
    private func episodeFrame(in area: CGRect, placement: EpisodeMiniPlayerPlacement?, frameHeight: CGFloat) -> CGRect {
        let corner = placement?.corner ?? .bottomEnd
        let video = episodeVideoRect(in: area, corner: corner)
        guard placement?.isDocked == true else {
            return CGRect(x: video.minX, y: video.minY, width: video.width, height: frameHeight)
        }
        let isLeft = corner.isStart != view.isRightToLeft
        let width = EpisodeMiniDockTab.width
        return CGRect(
            x: isLeft ? area.minX : area.maxX - width,
            y: video.midY - EpisodeMiniDockTab.height / 2,
            width: width,
            height: frameHeight
        )
    }

    // MARK: Mini player drag

    @objc private func handleMiniPlayerPan(_ pan: PlatformPanGestureRecognizer) {
        switch pan.state {
        case .began, .changed:
            miniPlayerReleaseVelocity = nil
            miniPlayerDrag = pan.translation(in: view)
            layoutOverlays()
        case .ended:
            releaseMiniPlayer(velocity: pan.velocity(in: view))
        default:
            releaseMiniPlayer(velocity: .zero)
        }
    }

    /// Tells the ViewModel where the video was let go, which picks its corner or docks it; it settles there once the
    /// new place comes back, or where it was if the place stays.
    private func releaseMiniPlayer(velocity: CGPoint) {
        guard let drag = miniPlayerDrag, let overlays,
              let model = (overlays.miniPlayer as? SwiftUIListeningMiniPlayerScreen)?.model
        else { return }
        let isMainOnTop = pages.last?.main.entry.isMain ?? true
        let (leading, trailing) = overlaySideInsets
        let area = episodeVideoArea(leading: leading, trailing: trailing, isMainOnTop: isMainOnTop)
        let placement = model.episodePlacement
        let video = episodeVideoRect(in: area, corner: placement?.corner ?? .bottomEnd)
        let isLeft = (placement?.corner.isStart ?? false) != view.isRightToLeft
        // Docked, the tab stands for the video centered on the side's edge, half of it out of the room.
        let center = placement?.isDocked == true
            ? CGPoint(x: isLeft ? area.minX : area.maxX, y: video.midY)
            : CGPoint(x: video.midX, y: video.midY)
        miniPlayerReleaseVelocity = velocity
        model.send(
            EpisodeMiniPlayerUiEventOnDragEnd(
                drag: EpisodeMiniPlayerDragModel(
                    centerX: Float(center.x + drag.x - area.minX),
                    centerY: Float(center.y + drag.y - area.minY),
                    velocityX: Float(velocity.x),
                    velocityY: Float(velocity.y),
                    areaWidth: Float(area.width),
                    areaHeight: Float(area.height),
                    videoWidth: Float(video.width),
                    isRightToLeft: view.isRightToLeft
                )
            )
        )
        // A drag that lands where it began brings no new place to settle on.
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.15) { [weak self] in
            guard self?.miniPlayerReleaseVelocity != nil else { return }
            self?.settleMiniPlayer()
        }
    }

    /// Springs the video from where it was let go into its place, the drag's speed carried on.
    private func settleMiniPlayer() {
        guard let velocity = miniPlayerReleaseVelocity else {
            view.invalidateLayout()
            return
        }
        miniPlayerReleaseVelocity = nil
        miniPlayerDrag = nil
        #if os(iOS)
        let distance = max(hypot(velocity.x, velocity.y), 1)
        UIView.animate(
            withDuration: 0.45,
            delay: 0,
            usingSpringWithDamping: 0.82,
            initialSpringVelocity: min(distance / 400, 4),
            options: [.allowUserInteraction, .beginFromCurrentState]
        ) {
            self.layoutOverlays()
        }
        #else
        NSAnimationContext.runAnimationGroup { context in
            context.duration = 0.3
            context.allowsImplicitAnimation = true
            self.layoutOverlays()
        }
        #endif
        view.invalidateLayout()
    }

    /// How far above the window's bottom edge the mini player rests: on the tab bar over the tabs, on the edge under
    /// any other page.
    private func miniPlayerBase(isMainOnTop: Bool) -> CGFloat {
        isMainOnTop ? max(view.safeAreaInsets.bottom, tabsBottomInset) : view.safeAreaInsets.bottom
    }

    /// How far the tabs' bottom is covered: what they report, or the tab bar itself where it floats over them. On iOS
    /// 26 and later the floating bar leaves the tabs' safe area at zero, which let the episode's video and the snackbar
    /// sit on it.
    private var tabsBottomInset: CGFloat {
        let reported = tabsModel?.bottomInset ?? 0
        #if os(iOS)
        if let bar = shownTabBarFrame, bar.midY > view.bounds.midY {
            return max(reported, view.bounds.height - bar.minY)
        }
        #endif
        return reported
    }

    #if os(iOS)
    /// The tab bar's frame in the root's view while it shows: at the bottom on an iPhone, at the top on an iPad.
    private var shownTabBarFrame: CGRect? {
        guard let tabsView = tabsController?.view, tabsView.window != nil,
              let bar = tabBar(in: tabsView),
              !bar.isHidden, bar.alpha > 0.01, bar.bounds.height > 0
        else { return nil }
        return bar.convert(bar.bounds, to: view)
    }

    /// The tabs' `UITabBar`, searched for once and kept while it stays in their tree: the layout reads it on every step
    /// of the mini player's drag, and the search walks every view of the tabs, their lists' cells included.
    private func tabBar(in tabsView: UIView) -> UITabBar? {
        if let cachedTabBar, cachedTabBar.isDescendant(of: tabsView) {
            return cachedTabBar
        }
        cachedTabBar = tabsView.firstDescendant(of: UITabBar.self)
        return cachedTabBar
    }
    #endif

    /// The mini player's card, only as wide as `miniPlayerMaxWidth`, centered between the room either side.
    private func miniPlayerHorizontalFrame(leading: CGFloat, trailing: CGFloat) -> (x: CGFloat, width: CGFloat) {
        let availableWidth = view.bounds.width - leading - trailing
        let width = min(availableWidth, Self.miniPlayerMaxWidth)
        return (leading + (availableWidth - width) / 2, width)
    }

    /// The window's safe area with the sidebar, which sits on the leading side, counted as that side's.
    private var overlaySafeArea: PlatformEdgeInsets {
        var safeArea = view.safeAreaInsets
        if view.isRightToLeft {
            safeArea.right += overlayLeadingInset
        } else {
            safeArea.left += overlayLeadingInset
        }
        return safeArea
    }

    private var overlaySideInsets: (left: CGFloat, right: CGFloat) {
        let safeArea = overlaySafeArea
        return (safeArea.left, safeArea.right)
    }

    private func layoutOverlays() {
        guard let overlays else { return }
        let bounds = view.bounds
        let isRightToLeft = view.isRightToLeft
        let safeArea = overlaySafeArea
        var bottomInset = overlayBottomInset

        // The card and the snackbar stay above the mini player, so what a tab floats over its list reads only their room.
        var coveredAboveBar: CGFloat = 0
        defer { RootBottomOverlay.shared.report(height: coveredAboveBar) }
        bottomInset = layoutMiniPlayer(overlays, leading: safeArea.left, trailing: safeArea.right, bottomInset: bottomInset)

        // The card goes where the shared one does (`DayStudyBackgroundCardLayout`): bottom trailing on wide windows,
        // across the width on narrow ones, above the tab bar or the screen's bottom bar on both.
        let cardView: PlatformView = overlays.card.viewController.view
        let cardHost = overlays.cardHost
        cardView.isHidden = !cardHost.isHosted
        if cardHost.isHosted {
            let layout = DayStudyBackgroundCardLayout.shared
            // At least a point until SwiftUI reports its height, so the hosted view is laid out to measure.
            let height = max(CGFloat(cardHost.heightPoints), 1)
            let frame: CGRect
            if isWide {
                let edge = CGFloat(layout.WIDE_EDGE_PADDING_DP)
                let width = min(CGFloat(layout.WIDE_CARD_WIDTH_DP), bounds.width - safeArea.left - safeArea.right - 2 * edge)
                // The trailing corner: the right one, or the left one in a right to left language.
                frame = CGRect(
                    x: isRightToLeft ? safeArea.left + edge : bounds.width - safeArea.right - edge - width,
                    y: bounds.height - bottomInset - edge - height,
                    width: width,
                    height: height
                )
            } else {
                let horizontal = CGFloat(layout.NARROW_HORIZONTAL_PADDING_DP)
                frame = CGRect(
                    x: safeArea.left + horizontal,
                    y: bounds.height - bottomInset - CGFloat(layout.NARROW_BOTTOM_PADDING_DP) - height,
                    width: bounds.width - safeArea.left - safeArea.right - 2 * horizontal,
                    height: height
                )
            }
            cardView.frame = frame
            coveredAboveBar = bounds.height - bottomInset - frame.minY
        }

        guard let snackbarView = snackbarController?.view else { return }
        snackbarView.isHidden = !snackbar.isHosted
        if snackbar.isHosted {
            let margin: CGFloat = 12
            let width = min(bounds.width - safeArea.left - safeArea.right - 2 * margin, 600)
            let height = max(snackbar.height, 1)
            snackbarView.frame = CGRect(
                x: safeArea.left + (bounds.width - safeArea.left - safeArea.right - width) / 2,
                y: bounds.height - bottomInset - margin - height,
                width: width,
                height: height
            )
            coveredAboveBar = max(coveredAboveBar, margin + height)
        }
    }

    // MARK: App

    #if os(iOS)
    /// The window follows the in-app theme.
    private func applyTheme() {
        guard let theme else { return }
        let style: UIUserInterfaceStyle
        switch theme.name {
        case "LIGHT": style = .light
        case "DARK": style = .dark
        default: style = .unspecified
        }
        overrideUserInterfaceStyle = style
        view.window?.overrideUserInterfaceStyle = style
    }

    /// The app's foreground and background, which `AndroidAppRoot` follows through the Android lifecycle.
    private func observeLifecycle() {
        let center = NotificationCenter.default
        lifecycleObservers = [
            center.addObserver(
                forName: UIApplication.willEnterForegroundNotification,
                object: nil,
                queue: .main
            ) { [weak self] _ in
                self?.session.onForegrounded()
            },
            center.addObserver(
                forName: UIApplication.didEnterBackgroundNotification,
                object: nil,
                queue: .main
            ) { [weak self] _ in
                self?.session.onBackgrounded()
            },
        ]
    }
    #else
    /// The app follows the in-app theme.
    private func applyTheme() {
        guard let theme else { return }
        switch theme.name {
        case "LIGHT": NSApplication.shared.appearance = NSAppearance(named: .aqua)
        case "DARK": NSApplication.shared.appearance = NSAppearance(named: .darkAqua)
        default: NSApplication.shared.appearance = nil
        }
    }

    /// The app becoming active or not, which `AndroidAppRoot` follows through the Android lifecycle, and the Back command.
    private func observeLifecycle() {
        let center = NotificationCenter.default
        lifecycleObservers = [
            center.addObserver(
                forName: NSApplication.didBecomeActiveNotification,
                object: nil,
                queue: .main
            ) { [weak self] _ in
                guard let self, self.hasForegrounded else { return }
                self.session.onForegrounded()
            },
            center.addObserver(
                forName: NSApplication.didResignActiveNotification,
                object: nil,
                queue: .main
            ) { [weak self] _ in
                self?.session.onBackgrounded()
            },
            center.addObserver(forName: .nativeRootGoBack, object: nil, queue: .main) { [weak self] _ in
                self?.goBack()
            },
        ]
    }

    /// The Back command: the shared stack pops its top page, as a back swipe does on iOS. Not while a sheet or dialog
    /// route is on top, which closes through its own controls or Escape (and may refuse to, as delete account does).
    private func goBack() {
        // The screen beside the profile is a sheet route, and still what Back closes, unless a sheet or dialog is shown
        // over it: that one closes through its own controls, and the pane's ViewModel would leave under it (or pop it).
        if let profilePane {
            if lastState?.overlays.last(where: { $0.isShown })?.entry === profilePane.record.entry {
                closeProfilePane(profilePane.record)
            }
            return
        }
        // The day's dialog is what Back closes, as the page it is on a narrow window.
        if let top = lastState?.overlays.last(where: { $0.isShown }) {
            if records[ObjectIdentifier(top.entry)]?.screen is WideDialogScreen {
                navigation.navigateBack()
            }
            return
        }
        // The page of the book beside the Books list is not in `pages`, and still what Back closes.
        if pages.count == 1, listPaneWidth != nil {
            ListSidePane.shared.closeOpenItem?()
            return
        }
        guard pages.count > 1, pages.last?.acceptsBackSwipe == true else { return }
        navigation.navigateBack()
    }
    #endif
}

#if os(iOS)
extension NativeRootController: UINavigationControllerDelegate, UIGestureRecognizerDelegate {
    // MARK: Back swipe

    func gestureRecognizerShouldBegin(_ gestureRecognizer: UIGestureRecognizer) -> Bool {
        guard gestureRecognizer === stack.interactivePopGestureRecognizer || gestureRecognizer === minimizeEdgePan
        else { return true }
        guard stack.viewControllers.count > 1, stack.transitionCoordinator == nil,
              let top = stack.topViewController as? NativeRootPageController, top.acceptsBackSwipe
        else { return false }
        // The watch page takes its own swipe, which shrinks it into the mini player; every other page the system's.
        let isMinimizing = top.main.screen is EpisodeMinimizingScreen
        return gestureRecognizer === minimizeEdgePan ? isMinimizing : !isMinimizing
    }

    /// The edge swipe only takes a touch that starts at the leading edge, and no other gesture waits for it to fail:
    /// SwiftUI puts a page's buttons and drags behind one recognizer, and a failure requirement on the swipe kept every
    /// button of a freshly opened watch page from firing, the minimize chevron included, until a scroll reset it.
    func gestureRecognizer(_ gestureRecognizer: UIGestureRecognizer, shouldReceive touch: UITouch) -> Bool {
        guard gestureRecognizer === minimizeEdgePan, let view = gestureRecognizer.view else { return true }
        let x = touch.location(in: view).x
        return view.isRightToLeft ? x >= view.bounds.width - Self.edgeSwipeZone : x <= Self.edgeSwipeZone
    }

    // MARK: Minimize

    func navigationController(
        _ navigationController: UINavigationController,
        animationControllerFor operation: UINavigationController.Operation,
        from fromVC: UIViewController,
        to toVC: UIViewController
    ) -> UIViewControllerAnimatedTransitioning? {
        let isReducedMotion = UIAccessibility.isReduceMotionEnabled
        switch operation {
        case .pop:
            guard let leaving = fromVC as? NativeRootPageController,
                  let screen = leaving.main.screen as? EpisodeMinimizingScreen
            else { return nil }
            let isMainBelow = (toVC as? NativeRootPageController)?.main.entry.isMain ?? false
            // A stopped episode leaves no mini player to land on, so its page only fades.
            let isFlying = !isReducedMotion && screen.landsInMiniPlayer
            let miniPlayer = (overlays?.miniPlayer as? SwiftUIListeningMiniPlayerScreen)?.model
            if isFlying {
                miniPlayer?.landNextEntrance()
            }
            return EpisodeMinimizeAnimator(
                stageFrame: screen.stageFrame,
                targetFrame: miniPlayerVideoFrame(isMainBelow: isMainBelow),
                isReducedMotion: !isFlying,
                onLanded: { [weak self] flyingView, isCancelled in
                    guard !isCancelled else {
                        miniPlayer?.cancelLanding()
                        flyingView?.removeFromSuperview()
                        return
                    }
                    self?.holdLandedStage(flyingView)
                }
            )
        case .push:
            guard let arriving = toVC as? NativeRootPageController, arriving.main.screen is EpisodeMinimizingScreen
            else { return nil }
            return EpisodeExpandAnimator(isReducedMotion: isReducedMotion)
        default:
            return nil
        }
    }

    func navigationController(
        _ navigationController: UINavigationController,
        interactionControllerFor animationController: UIViewControllerAnimatedTransitioning
    ) -> UIViewControllerInteractiveTransitioning? {
        animationController is EpisodeMinimizeAnimator ? minimizeInteraction : nil
    }

    /// The stage that flew onto the mini player stays over its spot a moment, until the video, which the page's leaving
    /// brings back, shows under it, then fades: otherwise the spot stays empty for the few frames between.
    private func holdLandedStage(_ flyingView: UIView?) {
        guard let flyingView else { return }
        let frame = flyingView.convert(flyingView.bounds, to: view)
        flyingView.removeFromSuperview()
        flyingView.frame = frame
        view.addSubview(flyingView)
        UIView.animate(withDuration: 0.15, delay: 0.2, options: [.curveEaseOut]) {
            flyingView.alpha = 0
        } completion: { _ in
            flyingView.removeFromSuperview()
        }
    }

    /// The stage's drag: its start pops the page under the drag's control; its end, past the way or flung, finishes
    /// the pop, which `finishBackSwipe` then tells the shared stack about as for a back swipe.
    private func handleMinimizeDrag(_ drag: EpisodeMinimizeDrag, on page: NativeRootPageController) -> Bool {
        switch drag {
        case .began:
            let stageTop = (page.main.screen as? EpisodeMinimizingScreen)?.stageFrame?.minY ?? 0
            return beginMinimize(of: page) { isMainBelow in
                self.miniPlayerVideoFrame(isMainBelow: isMainBelow).minY - stageTop
            }
        case let .changed(translation):
            minimizeInteraction?.update(translation: translation)
        case let .ended(translation, predictedTranslation):
            minimizeInteraction?.end(translation: translation, predictedTranslation: predictedTranslation)
            minimizeInteraction = nil
        case .cancelled:
            minimizeInteraction?.cancel()
            minimizeInteraction = nil
        }
        return true
    }

    @objc private func handleMinimizeEdgePan(_ pan: UIScreenEdgePanGestureRecognizer) {
        // Away from the leading edge, which travels left in a right-to-left language.
        let direction: CGFloat = view.isRightToLeft ? -1 : 1
        let translation = pan.translation(in: view).x * direction
        switch pan.state {
        case .began:
            guard let page = stack.topViewController as? NativeRootPageController else { return }
            let width = view.bounds.width
            _ = beginMinimize(of: page) { _ in width }
        case .changed:
            minimizeInteraction?.update(translation: translation)
        case .ended:
            // A quarter of a second of the swipe's speed carried on, as `DragGesture` predicts its end.
            let predicted = translation + pan.velocity(in: view).x * direction / 4
            minimizeInteraction?.end(translation: translation, predictedTranslation: predicted)
            minimizeInteraction = nil
        default:
            minimizeInteraction?.cancel()
            minimizeInteraction = nil
        }
    }

    private func beginMinimize(
        of page: NativeRootPageController,
        travel: (_ isMainBelow: Bool) -> CGFloat
    ) -> Bool {
        let controllers = stack.viewControllers
        guard minimizeInteraction == nil, stack.topViewController === page, controllers.count > 1,
              stack.transitionCoordinator == nil, page.acceptsBackSwipe
        else { return false }
        let isMainBelow = (controllers[controllers.count - 2] as? NativeRootPageController)?.main.entry.isMain ?? false
        minimizeInteraction = EpisodeMinimizeInteraction(travel: travel(isMainBelow))
        stack.popViewController(animated: true)
        return true
    }

    /// Where the mini player's video rests once the page underneath shows, in the window: in the corner the person last
    /// moved it to, within the room the page underneath leaves it (`episodeVideoArea`). Never docked: the mini player
    /// comes back as a video once the watch page opens.
    private func miniPlayerVideoFrame(isMainBelow: Bool) -> CGRect {
        let model = (overlays?.miniPlayer as? SwiftUIListeningMiniPlayerScreen)?.model
        let area = episodeVideoArea(leading: miniPlayerLeading, trailing: miniPlayerTrailing, isMainOnTop: isMainBelow)
        let frame = episodeVideoRect(in: area, corner: model?.episodePlacement?.corner ?? .bottomEnd)
        return view.convert(frame, to: nil)
    }

    /// Only a back swipe the user finishes pops the shared stack: the stack never drops a page on its own otherwise,
    /// so a page count that differs for any other reason (a call UIKit ignored mid-transition) changes nothing.
    func navigationController(
        _ navigationController: UINavigationController,
        willShow viewController: UIViewController,
        animated: Bool
    ) {
        guard let coordinator = navigationController.transitionCoordinator, coordinator.isInteractive,
              let leavingPage = coordinator.viewController(forKey: .from) as? NativeRootPageController
        else { return }
        coordinator.animate(alongsideTransition: nil) { [weak self] context in
            guard !context.isCancelled else { return }
            self?.finishBackSwipe(leaving: leavingPage)
        }
    }

    func navigationController(
        _ navigationController: UINavigationController,
        didShow viewController: UIViewController,
        animated: Bool
    ) {
        disposeLeavingRecordsIfSettled()
    }

    /// The shared stack pops what the page showed (the study beside a day leaves with it), and its next state matches
    /// the stack again.
    private func finishBackSwipe(leaving leavingPage: NativeRootPageController) {
        guard pages.contains(where: { $0 === leavingPage }) else { return }
        pages.removeAll { $0 === leavingPage }
        navigation.navigateBack()
    }
}
#else
extension Notification.Name {
    /// Posted by the Mac app's Back command, which the root on screen follows.
    static let nativeRootGoBack = Notification.Name("NativeRootGoBack")
}
#endif

#if os(iOS)
/// The SwiftUI root of the app, drawing the shared back stack with `NativeRootController` instead of Compose.
struct NativeRootView: UIViewControllerRepresentable {
    let nativeScreenFactory: SwiftUINativeScreenFactory

    func makeUIViewController(context: Context) -> NativeRootController {
        NativeRootController(screenFactory: nativeScreenFactory)
    }

    func updateUIViewController(_ uiViewController: NativeRootController, context: Context) {}

    static func dismantleUIViewController(_ uiViewController: NativeRootController, coordinator: ()) {
        uiViewController.dispose()
    }
}
#else
/// How much of the Mac's window the tabs' sidebar takes, which the window adds to its smallest width.
@Observable
final class RootSidebar {
    static let shared = RootSidebar()

    /// How long a width has to last: the sidebar passes through many as it slides in or out.
    private static let settlingTime = DispatchTimeInterval.milliseconds(150)

    private(set) var width: CGFloat = 0
    @ObservationIgnored private var reported: CGFloat = 0
    @ObservationIgnored private var pendingUpdate: DispatchWorkItem?

    private init() {}

    /// Called from the root's layout, so the window never hears of it there: a new smallest size can resize it.
    fileprivate func report(width newWidth: CGFloat) {
        let rounded = newWidth.rounded()
        guard rounded != reported else { return }
        reported = rounded
        pendingUpdate?.cancel()
        let update = DispatchWorkItem { [self] in
            if width != rounded {
                width = rounded
            }
        }
        pendingUpdate = update
        DispatchQueue.main.asyncAfter(deadline: .now() + Self.settlingTime, execute: update)
    }
}

/// The SwiftUI root of the Mac app, drawing the shared back stack with `NativeRootController`.
struct NativeRootView: NSViewControllerRepresentable {
    let nativeScreenFactory: SwiftUINativeScreenFactory

    func makeNSViewController(context: Context) -> NativeRootController {
        NativeRootController(screenFactory: nativeScreenFactory)
    }

    func updateNSViewController(_ nsViewController: NativeRootController, context: Context) {}

    static func dismantleNSViewController(_ nsViewController: NativeRootController, coordinator: ()) {
        nsViewController.dispose()
    }
}
#endif

private extension NativeRootSnackbarModel.SyncStatus {
    /// Nil for `SyncStatusPhase.hidden`, so the snackbar shows nothing between messages.
    init?(_ phase: SyncStatusPhase) {
        switch phase {
        case .bringingData: self = .bringingData
        case .allSet: self = .allSet
        case .failed: self = .failed
        default: return nil
        }
    }
}

#if os(iOS)
private extension UIView {
    /// The first view of that type in this one's tree, breadth first.
    func firstDescendant<T: UIView>(of type: T.Type) -> T? {
        var queue = subviews
        while !queue.isEmpty {
            let next = queue.removeFirst()
            if let match = next as? T {
                return match
            }
            queue.append(contentsOf: next.subviews)
        }
        return nil
    }
}
#endif
