import Shared
import SwiftUI
#if os(iOS)
import UIKit
#else
import AppKit
#endif

/// A screen whose content is dragged up to the leading edge, so the back swipe there would leave it instead of dragging:
/// it goes back through its own controls only, on the Mac too.
protocol BackSwipeRefusingScreen: AnyObject {}

/// A screen told when the verse selection panel sits beside it, and in what page.
protocol SelectionPanelAwareScreen: AnyObject {
    func onSelectionPanelBesideChange(_ page: ReaderPageWithPanel?)
}

/// A page of the root's stack: an entry's screen, with the study beside it while the study pane shows, and the verse
/// selection panel beside it where the root says so (`isSelectionBeside`) or over its bottom elsewhere, as
/// `StudyPanelScene` and `VerseSelectionScene` lay them out.
final class NativeRootPageController: PlatformViewController {
    let main: RootEntryRecord
    private let mainController: PlatformViewController
    private var detail: RootEntryRecord?
    private var panel: RootEntryRecord?
    /// A screen beside the main one, at its trailing side, and how wide: a book beside the Books list or a profile
    /// screen beside the Profile tab. On the Mac the book is a page the root lays over the room this one leaves it, so
    /// there is a width without a screen.
    private var trailingPane: RootEntryRecord?
    private var trailingPaneWidth: CGFloat = 0
    private let trailingPaneSeparator = SeparatorLineView()
    /// Whether another page covers this one (the Mac), which hides the pane beside the tabs and its separator.
    private var isCovered = false
    /// Whether the verse selection panel sits beside the main screen, not over its bottom.
    private var isPanelBeside = false
    private var pageWithPanel: ReaderPageWithPanel?
    /// The share of the width the main screen keeps beside its study, nil until the person drags the divider.
    private var savedReadingFraction: CGFloat?
    private var dragStartFraction: CGFloat = 0
    /// While the user drags the divider, the page keeps the drag's share instead of the committed one a render brings.
    private var draggedFraction: CGFloat?
    private let divider = PaneDividerView()
    /// The main screen's share of a page this wide, from the share kept (or dragged to), within what each pane needs.
    private let readingFraction: (_ savedFraction: CGFloat?, _ width: CGFloat) -> CGFloat
    private let onReadingFractionCommit: (CGFloat) -> Void

    /// `content` stands in for the main entry's screen: the tab bar for the main route, or the page of a route the
    /// root can't draw yet.
    init(
        main: RootEntryRecord,
        content: PlatformViewController?,
        readingFraction: @escaping (_ savedFraction: CGFloat?, _ width: CGFloat) -> CGFloat,
        onReadingFractionCommit: @escaping (CGFloat) -> Void
    ) {
        self.main = main
        mainController = content ?? main.screen?.viewController ?? PlatformHostingController(rootView: EmptyView())
        self.readingFraction = readingFraction
        self.onReadingFractionCommit = onReadingFractionCommit
        super.init(nibName: nil, bundle: nil)
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not supported")
    }

    /// Whether this page shows the entry's screen, as its main entry, its study or its panel.
    func shows(_ record: RootEntryRecord) -> Bool {
        main === record || detail === record || panel === record || trailingPane === record
    }

    /// How much of the page's bottom its screens cover with a bar or the narrow verse selection panel, which the
    /// root's snackbar and background study card stay above.
    var bottomOverlayHeight: CGFloat {
        let panelHeight = isPanelBeside ? 0 : panel?.panelHeight ?? 0
        return max(main.bottomOverlayHeight, detail?.bottomOverlayHeight ?? 0, panelHeight)
    }

    /// The panel takes no back swipe (nor the Mac's Back command): it closes through its own controls, which clear the
    /// selection, so going back would pop the reader under it while the shared stack only drops the panel. Neither does
    /// a screen that refuses it.
    var acceptsBackSwipe: Bool {
        panel == nil && !(main.screen is BackSwipeRefusingScreen)
    }

    #if os(macOS)
    /// The page's title for the window, nil for the tabs, which have one each.
    var windowTitle: PageWindowTitle? {
        (mainController as? PageHostingController)?.windowTitle
    }

    /// Takes the page's bar away while another page covers it, and hides the page, without taking it out of the
    /// window (`PageCover`). The study and the verse selection never feed the window's bar. A book beside the list
    /// doesn't either (`isBarSuppressed`): the list's title and items hold the bar, and its own header closes it. It is
    /// covered only with the list, so it knows when it is on screen (`reportsShown`).
    func setCovered(_ isCovered: Bool, isHidden: Bool, isBarSuppressed: Bool = false) {
        if let cover = (mainController as? PageHostingController)?.cover {
            // Only on a change: every assignment of an observed property updates the screen's SwiftUI body.
            if cover.isCovered != isCovered {
                cover.isCovered = isCovered
            }
            if cover.isBarSuppressed != isBarSuppressed {
                cover.isBarSuppressed = isBarSuppressed
            }
        }
        // The tabs stay on screen for their sidebar, but the pane beside them goes under the page with their content.
        if self.isCovered != isCovered {
            self.isCovered = isCovered
            view.invalidateLayout()
        }
        if view.isHidden != isHidden {
            view.isHidden = isHidden
        }
    }

    /// Follows the window as it resizes, before the root's next render.
    func setTrailingPaneWidth(_ width: CGFloat) {
        guard trailingPaneWidth != width else { return }
        trailingPaneWidth = width
        view.invalidateLayout()
    }
    #endif

    /// The root's mini player under this page, which each pane keeps clear of as safe area: the main one (not on the
    /// main page, whose tabs make room themselves) and the book or profile pane beside it.
    func setMiniPlayerInset(main: CGFloat, trailing: CGFloat) {
        Self.setBottomInset(main, of: mainController)
        if let paneController = trailingPane?.screen?.viewController {
            Self.setBottomInset(trailing, of: paneController)
        }
    }

    private static func setBottomInset(_ inset: CGFloat, of controller: PlatformViewController) {
        #if os(iOS)
        if controller.additionalSafeAreaInsets.bottom != inset {
            controller.additionalSafeAreaInsets.bottom = inset
        }
        #else
        if controller.view.additionalSafeAreaInsets.bottom != inset {
            controller.view.additionalSafeAreaInsets.bottom = inset
        }
        #endif
    }

    #if os(iOS)
    override func viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = .systemBackground
        addDivider()
    }

    override func viewDidLayoutSubviews() {
        super.viewDidLayoutSubviews()
        layoutPanes()
    }
    #else
    override func loadView() {
        view = FlippedView()
    }

    override func viewDidLoad() {
        super.viewDidLoad()
        addDivider()
    }

    override func viewDidLayout() {
        super.viewDidLayout()
        layoutPanes()
    }
    #endif

    func update(
        detail: RootEntryRecord?,
        panel: RootEntryRecord?,
        trailingPane: RootEntryRecord? = nil,
        trailingPaneWidth: CGFloat = 0,
        isPanelBeside: Bool,
        savedReadingFraction: CGFloat?
    ) {
        loadViewIfNeeded()
        // One that opens while a finger or the mouse still drags over the text waits for the drag to end (`PhraseDrag`).
        let opensPanel = panel != nil && panel !== self.panel
        let panel = opensPanel && PhraseDrag.shared.holdBackPanelIfDragging() ? nil : panel
        self.detail = detail
        self.panel = panel
        self.trailingPane = trailingPane
        self.trailingPaneWidth = trailingPaneWidth
        self.isPanelBeside = isPanelBeside
        self.savedReadingFraction = savedReadingFraction
        panel?.onPanelHeightChange = { [weak self] in self?.view.invalidateLayout() }
        // Screens that left this page (a study no longer beside its reader) go, unless another page took them already.
        let kept = [
            mainController,
            detail?.screen?.viewController,
            panel?.screen?.viewController,
            trailingPane?.screen?.viewController,
        ].compactMap { $0 }
        for child in children where !kept.contains(where: { $0 === child }) {
            unembed(child)
        }
        if let detailScreen = detail?.screen {
            embedPane(detailScreen.viewController)
        }
        if let panelScreen = panel?.screen {
            embedPane(panelScreen.viewController)
        }
        if let paneScreen = trailingPane?.screen {
            embedPane(paneScreen.viewController)
        }
        view.invalidateLayout()
    }

    private func addDivider() {
        trailingPaneSeparator.isHidden = true
        divider.isHidden = true
        divider.addGestureRecognizer(PlatformPanGestureRecognizer(target: self, action: #selector(dragDivider)))
        view.addSubview(divider)
        view.addSubview(trailingPaneSeparator)
        embedPane(mainController)
    }

    private func layoutPanes() {
        // A page on its way out may have lost its screen to another one (a study that went beside its reader), whose
        // layout it would undo.
        guard mainController.parent === self else { return }
        let bounds = view.bounds
        let hasTrailingPane = trailingPaneWidth > 0
        trailingPaneSeparator.isHidden = !hasTrailingPane || isCovered
        if hasTrailingPane {
            // The main screen keeps the room the pane leaves, with its own bars: the tab bar and the list's search
            // and filters stay in reach beside the pane.
            divider.isHidden = true
            let width = min(trailingPaneWidth, bounds.width)
            let paneX = bounds.width - width
            setFrame(of: mainController.view, CGRect(x: 0, y: 0, width: paneX, height: bounds.height))
            if let paneController = trailingPane?.screen?.viewController {
                paneController.view.isHidden = isCovered
                setFrame(of: paneController.view, CGRect(x: paneX, y: 0, width: width, height: bounds.height))
            }
            setFrame(of: trailingPaneSeparator, CGRect(x: paneX - 0.5, y: 0, width: 0.5, height: bounds.height))
            return
        }
        let detailController = detail?.screen?.viewController
        let panelController = panel?.screen?.viewController
        // The panel takes the study's place beside the reader, or the place a closed study pane would have.
        // On a narrow page the panel covers the bottom, and a study under it stays hidden until the selection ends.
        let sideController = isPanelBeside ? (panelController ?? detailController) : nil
        divider.isHidden = sideController == nil
        let hasPanelBeside = sideController != nil && sideController === panelController
        reportPageWithPanel(
            hasPanelBeside ? ReaderPageWithPanel(width: bounds.width, hasFold: view.verticalFoldFrame != nil) : nil
        )
        // The fold is where the two parts of an iPhone Duo meet, with nothing to drag.
        divider.isDraggable = view.verticalFoldFrame == nil
        detailController?.view.isHidden = detailController !== sideController
        if let sideController {
            panelController?.view.isHidden = panelController !== sideController
            let (mainWidth, gap) = splitPanes(in: bounds.width)
            let sideX = mainWidth + gap
            setFrame(of: mainController.view, CGRect(x: 0, y: 0, width: mainWidth, height: bounds.height))
            setFrame(of: divider, CGRect(x: mainWidth, y: 0, width: gap, height: bounds.height))
            setFrame(
                of: sideController.view,
                CGRect(x: sideX, y: 0, width: max(bounds.width - sideX, 0), height: bounds.height)
            )
            return
        }
        setFrame(of: mainController.view, bounds)
        guard let panelController, let panel else { return }
        panelController.view.isHidden = false
        // At least a point until SwiftUI reports its height, so the hosted view is laid out to measure.
        let height = min(max(panel.panelHeight, 1), bounds.height * 0.9)
        panelController.view.frame = CGRect(x: 0, y: bounds.height - height, width: bounds.width, height: height)
    }

    /// Tells the main screen of a panel before it gives the panel its room, and that the panel left only once it has its
    /// own width back, so it never takes a passing width for one with no panel beside it.
    private func reportPageWithPanel(_ page: ReaderPageWithPanel?) {
        guard page != pageWithPanel else { return }
        pageWithPanel = page
        guard let screen = main.screen as? SelectionPanelAwareScreen else { return }
        if let page {
            screen.onSelectionPanelBesideChange(page)
        } else {
            DispatchQueue.main.async { [weak self, weak screen] in
                guard let self, pageWithPanel == nil else { return }
                screen?.onSelectionPanelBesideChange(nil)
            }
        }
    }

    /// The main pane's width and the gap before the one beside it: the fold's own place and room on an iPhone Duo, never
    /// a gap narrower than the divider.
    private func splitPanes(in width: CGFloat) -> (mainWidth: CGFloat, gap: CGFloat) {
        if let columns = FoldColumns(
            fold: view.verticalFoldFrame,
            minGap: PaneDividerView.width,
            mirroredWidth: view.isRightToLeft ? width : nil
        ) {
            return (columns.leadingWidth, columns.gap)
        }
        let fraction = draggedFraction ?? readingFraction(savedReadingFraction, width)
        return ((width * fraction).rounded(), PaneDividerView.width)
    }

    /// Lays the panes out left to right, mirrored for a right-to-left language as Compose's `Row` does.
    private func setFrame(of view: PlatformView, _ frame: CGRect) {
        guard self.view.isRightToLeft else {
            view.frame = frame
            return
        }
        view.frame = CGRect(
            x: self.view.bounds.width - frame.maxX,
            y: frame.minY,
            width: frame.width,
            height: frame.height
        )
    }

    @objc private func dragDivider(_ gesture: PlatformPanGestureRecognizer) {
        let width = view.bounds.width
        guard width > 0 else { return }
        let sign: CGFloat = view.isRightToLeft ? -1 : 1
        switch gesture.state {
        case .began:
            dragStartFraction = readingFraction(savedReadingFraction, width)
            draggedFraction = dragStartFraction
        case .changed:
            let fraction = dragStartFraction + sign * gesture.translation(in: view).x / width
            draggedFraction = readingFraction(fraction, width)
            view.invalidateLayout()
        case .ended, .cancelled, .failed:
            guard let fraction = draggedFraction else { return }
            // Kept here, so the panes stay where the drag left them without waiting for the root's next render.
            savedReadingFraction = fraction
            draggedFraction = nil
            onReadingFractionCommit(fraction)
        default:
            break
        }
    }

    /// Adds a pane under the divider, taking it from the page that showed it before.
    private func embedPane(_ child: PlatformViewController) {
        guard child.parent !== self else { return }
        if child.parent != nil {
            unembed(child)
        }
        embed(child, below: divider)
    }
}

extension PlatformView {
    /// Where the fold of an open iPhone Duo runs down this view, flat or half open, or nil where none does: the device
    /// is closed, or held so the fold runs across. Read while laying out, UIKit lays the view out again as it changes.
    var verticalFoldFrame: CGRect? {
        #if os(iOS)
        guard #available(iOS 27.1, *) else { return nil }
        return reservedRegions(kind: .division, options: .includeInactive)
            .map(\.frame)
            .first { $0.height > $0.width && $0.minX > 0 && $0.maxX < bounds.width }
        #else
        return nil
        #endif
    }
}

/// A hairline in the system's separator color, which follows the window's appearance.
private final class SeparatorLineView: PlatformView {
    override init(frame: CGRect) {
        super.init(frame: frame)
        #if os(iOS)
        backgroundColor = .separator
        isAccessibilityElement = false
        #else
        wantsLayer = true
        setAccessibilityElement(false)
        #endif
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not supported")
    }

    #if os(macOS)
    override var wantsUpdateLayer: Bool {
        true
    }

    override func updateLayer() {
        layer?.backgroundColor = NSColor.separatorColor.cgColor
    }
    #endif
}

/// The handle between the two panes, which the user drags to share the width, as `StudyPanelScene`'s divider.
private final class PaneDividerView: PlatformView {
    static let width: CGFloat = 20

    /// Whether the user can move it; the line a hinge draws between the panes stays where it is, with no grip.
    var isDraggable = true {
        didSet {
            guard isDraggable != oldValue else { return }
            grip.isHidden = !isDraggable
            #if os(iOS)
            isUserInteractionEnabled = isDraggable
            #endif
        }
    }

    private let line = PlatformView()
    private let grip = PlatformView()

    override init(frame: CGRect) {
        super.init(frame: frame)
        #if os(iOS)
        backgroundColor = .systemBackground
        line.backgroundColor = .separator
        grip.backgroundColor = .tertiaryLabel
        grip.layer.cornerRadius = 2
        isAccessibilityElement = false
        #else
        wantsLayer = true
        line.wantsLayer = true
        grip.wantsLayer = true
        grip.layer?.cornerRadius = 2
        setAccessibilityElement(false)
        #endif
        addSubview(line)
        addSubview(grip)
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not supported")
    }

    #if os(iOS)
    override func layoutSubviews() {
        super.layoutSubviews()
        layoutHandle(scale: window?.screen.scale ?? 2)
    }
    #else
    override var isFlipped: Bool {
        true
    }

    override var wantsUpdateLayer: Bool {
        true
    }

    /// The layers' colors follow the window's appearance, so they are set again whenever it changes.
    override func updateLayer() {
        layer?.backgroundColor = NSColor.windowBackgroundColor.cgColor
        line.layer?.backgroundColor = NSColor.separatorColor.cgColor
        grip.layer?.backgroundColor = NSColor.tertiaryLabelColor.cgColor
    }

    override func layout() {
        super.layout()
        layoutHandle(scale: window?.backingScaleFactor ?? 2)
    }

    override func resetCursorRects() {
        addCursorRect(bounds, cursor: .resizeLeftRight)
    }
    #endif

    private func layoutHandle(scale: CGFloat) {
        line.frame = CGRect(x: (bounds.width - 1 / scale) / 2, y: 0, width: 1 / scale, height: bounds.height)
        grip.frame = CGRect(x: (bounds.width - 4) / 2, y: (bounds.height - 32) / 2, width: 4, height: 32)
    }
}
