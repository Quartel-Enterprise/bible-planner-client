import Observation
import Shared
import SwiftUI
import UIKit

/// How a shared sheet or dialog route shows over the root.
enum NativePresentationStyle {
    /// A page sheet resting at these heights, with a grabber.
    case sheet(detents: [UISheetPresentationController.Detent])
    /// Rests as tall as its content (`NativePresentation.contentHeight`), and goes up when dragged. A Mac sheet as large
    /// as its content.
    case contentSheet
    /// A full height sheet to write in: no wider than a page of notes on an iPad, at the side of an iPhone on its side,
    /// where the text stays in sight, and on the lower half of an iPhone Duo standing half open when the screen asks
    /// (`NativePresentation.restsBelowFold`).
    case writingSheet
    /// The whole screen on an iPhone, with no swipe down, so the screen has a close button of its own; a full height
    /// sheet on an iPad.
    case fullScreenOnPhone
    /// A clear layer over the whole screen, for a system alert or a progress card over the screens below.
    case dialog

    /// Half the screen, or all of it once dragged up: a few rows or buttons that fit in half.
    static var resizableSheet: NativePresentationStyle {
        .sheet(detents: [.medium(), .large()])
    }

    /// All of the screen from the start: content that half the screen cuts, as the preferences and the lists do.
    static var fullHeightSheet: NativePresentationStyle {
        .sheet(detents: [.large()])
    }

    /// A Mac sheet as large as its content; here the resizable sheet.
    static var fittedSheet: NativePresentationStyle {
        resizableSheet
    }
}

/// Whether a presented screen has finished coming in, read from the SwiftUI environment by content that UIKit only
/// takes once its controller is on screen (an alert, which UIKit drops while its presenter is still being presented).
@Observable
final class NativePresentation {
    fileprivate(set) var isOnScreen = false
    /// Set by the screen of a `writingSheet` while it belongs under the fold of a half open iPhone Duo.
    @ObservationIgnored var restsBelowFold = false {
        didSet {
            if restsBelowFold != oldValue { onRestChange() }
        }
    }

    /// The height of a `contentSheet`'s content with its bar, told by the screen.
    @ObservationIgnored var contentHeight: CGFloat? {
        didSet {
            if contentHeight != oldValue { onContentHeightChange() }
        }
    }

    @ObservationIgnored fileprivate var onRestChange: () -> Void = {}
    @ObservationIgnored fileprivate var onContentHeightChange: () -> Void = {}
}

/// Presents a SwiftUI screen as a system sheet over the root, for a route the shared UI draws as a sheet.
///
/// The root decides when it shows (see `NativeRootController`); this only waits for UIKit to be ready, by following the
/// transition in flight or the host's view reaching a window rather than a timer. A swipe down is the user closing the
/// sheet: it goes to the screen's ViewModel, which pops the route, or, for a screen without a ViewModel to tell, the
/// sheet pops its own route.
final class NativeSheetPresenter: NSObject, UIAdaptivePresentationControllerDelegate {
    let viewController: UIViewController
    private let presentation: NativePresentation
    /// The ViewModel's dismissal, or nil when the sheet pops its own route on a swipe down.
    private let onUserDismiss: (() -> Void)?
    private let canUserDismiss: () -> Bool
    /// How the hosted SwiftUI screen shows, or nil for a controller presented as it is (a system alert).
    private let style: NativePresentationStyle?
    private weak var host: UIViewController?
    /// Pops this sheet's route, from the host that presents it.
    private var popRoute: () -> Void = {}
    private var isWanted = false
    /// Waits for a view to reach or leave a window, while the host or the controller on top is off screen (the app in
    /// the background, or a back stack restored before its window).
    private var windowObserver: WindowChangeObserver?
    /// Turns of the run loop spent waiting for a transition UIKit gave no coordinator for, capped before it waits for a
    /// window change instead.
    private var retriesWithoutCoordinator = 0
    /// Waits for the app to come back, which a controller dismissed while off screen reports through no view.
    private var activationObserver: NSObjectProtocol?

    convenience init(
        rootView: some View,
        style: NativePresentationStyle = .resizableSheet,
        canUserDismiss: @escaping () -> Bool = { true },
        onUserDismiss: (() -> Void)? = nil
    ) {
        let presentation = NativePresentation()
        let hostingController = UIHostingController(
            rootView: rootView
                .environment(presentation)
                .background {
                    // The system draws a sheet below its full height as glass, which leaves dark mode's text and the
                    // tint over the blurred screen below. Drawn here since the sheet drops the hosting view's color.
                    switch style {
                    case .sheet, .contentSheet, .writingSheet, .fullScreenOnPhone:
                        Color(uiColor: .systemBackground)
                            .ignoresSafeArea()
                    case .dialog:
                        EmptyView()
                    }
                }
        )
        switch style {
        case .sheet, .contentSheet, .fullScreenOnPhone:
            hostingController.modalPresentationStyle = .pageSheet
        case .writingSheet:
            hostingController.modalPresentationStyle = .formSheet
        case .dialog:
            hostingController.modalPresentationStyle = .overFullScreen
            hostingController.modalTransitionStyle = .crossDissolve
            hostingController.view.backgroundColor = .clear
        }
        self.init(
            viewController: hostingController,
            style: style,
            presentation: presentation,
            canUserDismiss: canUserDismiss,
            onUserDismiss: onUserDismiss
        )
    }

    /// Presents any controller as it is, such as a system alert for a route the shared UI draws as a dialog. It only
    /// closes through its own buttons, which reach the ViewModel, so nothing reports a swipe down.
    convenience init(viewController: UIViewController) {
        self.init(
            viewController: viewController,
            style: nil,
            presentation: NativePresentation(),
            canUserDismiss: { true },
            onUserDismiss: nil
        )
    }

    private init(
        viewController: UIViewController,
        style: NativePresentationStyle?,
        presentation: NativePresentation,
        canUserDismiss: @escaping () -> Bool,
        onUserDismiss: (() -> Void)?
    ) {
        self.viewController = viewController
        self.style = style
        self.presentation = presentation
        self.onUserDismiss = onUserDismiss
        self.canUserDismiss = canUserDismiss
        super.init()
        configurePresentation()
        presentation.onContentHeightChange = { [weak self] in
            guard let sheet = self?.viewController.sheetPresentationController else { return }
            sheet.animateChanges { sheet.invalidateDetents() }
        }
        guard case .writingSheet? = style else { return }
        presentation.onRestChange = { [weak self] in self?.updateWritingSheet() }
        viewController.registerForTraitChanges(
            [UITraitVerticalSizeClass.self]
        ) { [weak self] (_: UIViewController, _) in
            self?.updateWritingSheet()
        }
    }

    func present(from host: UIViewController, popRoute: @escaping () -> Void) {
        self.host = host
        self.popRoute = popRoute
        isWanted = true
        if !presentation.isOnScreen {
            Self.arriving.insert(ObjectIdentifier(self))
        }
        presentWhenReady()
    }

    func dismiss() {
        isWanted = false
        markArrived()
        stopWaitingForWindow()
        dismissWhenReady()
    }

    /// Sheets asked to show that UIKit hasn't put on screen yet, and what waits for them.
    private static var arriving: Set<ObjectIdentifier> = []
    private static var afterArrival: [() -> Void] = []

    /// Runs `action` once every sheet Compose asked for is on screen (or no longer wanted), at once when none is
    /// arriving: a message for the user then shows over the sheet coming back instead of under it.
    static func afterArrivingSheets(_ action: @escaping () -> Void) {
        if arriving.isEmpty {
            action()
        } else {
            afterArrival.append(action)
        }
    }

    deinit {
        Self.markArrived(ObjectIdentifier(self))
    }

    private func markArrived() {
        Self.markArrived(ObjectIdentifier(self))
    }

    private static func markArrived(_ presenter: ObjectIdentifier) {
        guard arriving.remove(presenter) != nil, arriving.isEmpty else { return }
        let actions = afterArrival
        afterArrival = []
        actions.forEach { $0() }
    }

    /// A sheet whose work can't be left halfway (an account being deleted) refuses the swipe down.
    func presentationControllerShouldDismiss(_ presentationController: UIPresentationController) -> Bool {
        canUserDismiss()
    }

    /// UIKit asks this again whenever the window's size class changes, so an iPhone Duo or an iPad window that gets
    /// narrower or wider moves the screen between the two.
    func adaptivePresentationStyle(
        for controller: UIPresentationController,
        traitCollection: UITraitCollection
    ) -> UIModalPresentationStyle {
        let isPhoneSized = traitCollection.horizontalSizeClass == .compact || traitCollection.verticalSizeClass == .compact
        return isPhoneSized ? .fullScreen : .none
    }

    /// The other styles keep UIKit's own adaptation, which it only uses for a delegate without that method.
    override func responds(to selector: Selector!) -> Bool {
        let adaptation = #selector(
            UIAdaptivePresentationControllerDelegate.adaptivePresentationStyle(for:traitCollection:)
        )
        if selector == adaptation {
            guard case .fullScreenOnPhone? = style else { return false }
        }
        return super.responds(to: selector)
    }

    func presentationControllerDidDismiss(_ presentationController: UIPresentationController) {
        // Compose already asked it to go (its route popped, or a Compose route above it): popping again would
        // remove another route.
        presentation.isOnScreen = false
        guard isWanted else { return }
        isWanted = false
        if let onUserDismiss {
            onUserDismiss()
        } else {
            popRoute()
        }
    }

    private func presentWhenReady() {
        guard isWanted else { return }
        // Shown again while it still slides away from an earlier dismissal.
        if viewController.isBeingDismissed {
            afterTransition(of: viewController) { [weak self] in self?.presentWhenReady() }
            return
        }
        guard viewController.presentingViewController == nil, let host else { return }
        guard host.view.window != nil else {
            waitForWindow(of: host.view)
            return
        }
        // The window's root, since the Compose controller is a child that doesn't present on its own.
        guard var presenter = host.view.window?.rootViewController else { return }
        while let presented = presenter.presentedViewController {
            // UIKit drops a presentation started while another one is still sliding away.
            if presented.isBeingDismissed || presented.isBeingPresented {
                afterTransition(of: presented) { [weak self] in self?.presentWhenReady() }
                return
            }
            presenter = presented
        }
        guard presenter.view.window != nil else {
            // From the root again on any change: that controller may be dismissed instead of reaching a window.
            waitForWindow(of: presenter.view)
            return
        }
        configurePresentation()
        retriesWithoutCoordinator = 0
        presenter.present(viewController, animated: true) { [weak self] in
            self?.presentation.isOnScreen = true
            self?.markArrived()
        }
    }

    /// Set before every presentation: a sheet that stepped aside and comes back may get a new presentation
    /// controller, which would lose the detents and the delegate that reports a swipe down.
    private func configurePresentation() {
        guard let style else { return }
        if let sheet = viewController.sheetPresentationController {
            sheet.prefersGrabberVisible = true
            switch style {
            case let .sheet(detents): sheet.detents = detents
            case .contentSheet:
                sheet.detents = [.fitting { [weak presentation] in presentation?.contentHeight }, .large()]
            case .writingSheet: configureWritingSheet(sheet)
            case .fullScreenOnPhone: sheet.detents = [.large()]
            case .dialog: break
            }
        }
        viewController.presentationController?.delegate = self
    }

    private func updateWritingSheet() {
        guard let sheet = viewController.sheetPresentationController else { return }
        sheet.animateChanges { configureWritingSheet(sheet) }
    }

    private func configureWritingSheet(_ sheet: UISheetPresentationController) {
        // Before it is presented the controller has no traits of its own yet, so the host's.
        let traits = viewController.presentingViewController == nil
            ? host?.traitCollection
            : viewController.traitCollection
        let isShort = traits?.verticalSizeClass == .compact
        viewController.preferredContentSize = isShort ? Self.sideSheetSize : Self.writingSheetSize
        if #available(iOS 27.0, *) {
            // Earlier systems can only center it there, over the text, so it keeps the whole screen.
            sheet.prefersEdgeAttachedInCompactHeight = true
            sheet.widthFollowsPreferredContentSizeWhenEdgeAttached = true
            sheet.preferredPlacement = isShort ? .trailing : .automatic
        }
        sheet.detents = presentation.restsBelowFold
            ? [.belowFold { [weak self] in self?.viewController.view.window }]
            : [.large()]
    }

    /// The width of a page of notes, and a height an iPad on its side still has.
    private static let writingSheetSize = CGSize(width: 560, height: 760)
    private static let sideSheetSize = CGSize(width: 380, height: 760)

    /// The waits hold the presenter strongly: Compose may drop the screen while the sheet still slides in, and a sheet
    /// nobody dismisses would stay on screen over a cleared ViewModel.
    private func dismissWhenReady() {
        // Shown again before it went away, or already gone: nothing is left to wait for.
        guard !isWanted, let presenting = viewController.presentingViewController else { return }
        // An interactive swipe also reports isBeingDismissed, and the user may still cancel it.
        guard !viewController.isBeingPresented, !viewController.isBeingDismissed else {
            afterTransition(of: viewController) { self.dismissWhenReady() }
            return
        }
        presentation.isOnScreen = false
        // From the presenting controller, so a sheet stacked on this one goes away with it.
        presenting.dismiss(animated: true)
    }

    /// Runs `action` once the transition moving `controller` ends, a swipe the user cancels included. Without a
    /// transition coordinator (a transition that hasn't started yet) it tries again on the next few turns of the run
    /// loop, then waits for the controller's view to reach or leave its window, which ends every presentation and
    /// dismissal, instead of trying again on every turn.
    private func afterTransition(of controller: UIViewController, _ action: @escaping () -> Void) {
        let isQueued = controller.transitionCoordinator?.animate(alongsideTransition: nil) { _ in
            // UIKit settles the controllers right after the transition's completion.
            DispatchQueue.main.async(execute: action)
        } ?? false
        if isQueued {
            retriesWithoutCoordinator = 0
            return
        }
        guard let view = controller.viewIfLoaded, retriesWithoutCoordinator >= Self.maxRetriesWithoutCoordinator else {
            retriesWithoutCoordinator += 1
            DispatchQueue.main.async(execute: action)
            return
        }
        retriesWithoutCoordinator = 0
        let observer = WindowChangeObserver { observer in
            observer.removeFromSuperview()
            action()
        }
        view.addSubview(observer)
    }

    private static let maxRetriesWithoutCoordinator = 3

    private func waitForWindow(of view: UIView) {
        stopWaitingForWindow()
        let observer = WindowChangeObserver { [weak self] _ in
            self?.stopWaitingForWindow()
            self?.presentWhenReady()
        }
        view.addSubview(observer)
        windowObserver = observer
        activationObserver = NotificationCenter.default.addObserver(
            forName: UIApplication.didBecomeActiveNotification,
            object: nil,
            queue: .main
        ) { [weak self] _ in
            self?.stopWaitingForWindow()
            self?.presentWhenReady()
        }
    }

    private func stopWaitingForWindow() {
        windowObserver?.removeFromSuperview()
        windowObserver = nil
        if let activationObserver {
            NotificationCenter.default.removeObserver(activationObserver)
        }
        activationObserver = nil
    }
}

private extension UISheetPresentationController.Detent {
    /// As tall as the content, half the screen until it was measured. An iPhone on its side only has the full height.
    static func fitting(contentHeight: @escaping () -> CGFloat?) -> UISheetPresentationController.Detent {
        .custom { context in
            guard context.containerTraitCollection.verticalSizeClass != .compact else { return nil }
            return min(contentHeight() ?? context.maximumDetentValue / 2, context.maximumDetentValue)
        }
    }

    /// The half of the window under an iPhone Duo's fold.
    static func belowFold(window: @escaping () -> UIWindow?) -> UISheetPresentationController.Detent {
        .custom { context in
            guard let window = window() else { return context.maximumDetentValue / 2 }
            // A detent doesn't count the safe area under it.
            return (window.bounds.height - ReaderFold.height) / 2 - window.safeAreaInsets.bottom
        }
    }
}

/// An empty view that reports once when its superview reaches or leaves a window, so a sheet waits for UIKit without
/// polling. Being added or removed is not a change: it compares with the window its superview had when it was added.
private final class WindowChangeObserver: UIView {
    private let onChange: (WindowChangeObserver) -> Void
    private weak var windowWhenAdded: UIWindow?
    private var hasReported = false

    init(onChange: @escaping (WindowChangeObserver) -> Void) {
        self.onChange = onChange
        super.init(frame: .zero)
        isHidden = true
        isUserInteractionEnabled = false
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not supported")
    }

    override func willMove(toSuperview newSuperview: UIView?) {
        super.willMove(toSuperview: newSuperview)
        if let newSuperview {
            windowWhenAdded = newSuperview.window
        } else {
            // Removed by its owner, which stopped waiting: nothing is left to report.
            hasReported = true
        }
    }

    override func didMoveToWindow() {
        super.didMoveToWindow()
        guard !hasReported, superview != nil, window !== windowWhenAdded else { return }
        hasReported = true
        // On the next turn, once the window has laid the view out and UIKit has settled the controllers.
        DispatchQueue.main.async { [self] in onChange(self) }
    }
}
