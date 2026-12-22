import Shared
import SwiftUI

/// A screen the root draws as a page on narrow windows and as a dialog over the screen below on wide ones.
protocol WideDialogScreen: AnyObject {
    func presentDialog(host: PlatformViewController, popRoute: @escaping () -> Void)

    func dismissDialog()

    /// Drops the page's controller once the root draws the dialog instead, so a narrowed window builds a new one: on
    /// the Mac a hosting view that fed the window's toolbar can't leave and come back.
    func releasePage()
}

/// Hosts a `WideDialogNavRoute`, or contact support, in SwiftUI: a page on narrow windows and a dialog over the screen below on wide ones.
/// Both are built over the same model, so resizing across the width keeps the screen as it was.
final class SwiftUIWideDialogScreen: NativeScreen, WideDialogScreen {
    private let makePage: () -> PlatformViewController
    private let makeDialog: () -> NativeSheetPresenter
    private let onDispose: () -> Void
    private var page: PlatformViewController?
    private var dialog: NativeSheetPresenter?

    /// `rootView` gets whether it is the dialog, which closes with an X instead of going back. `onUserDismiss` is the
    /// ViewModel's dismissal on a swipe down of the dialog; without one the dialog pops its own route.
    init<Content: View>(
        rootView: @escaping (_ isDialog: Bool) -> Content,
        onUserDismiss: (() -> Void)?,
        onDispose: @escaping () -> Void
    ) {
        makePage = { makePageController(rootView: rootView(false)) }
        makeDialog = {
            NativeSheetPresenter(rootView: rootView(true), style: .fullHeightSheet, onUserDismiss: onUserDismiss)
        }
        self.onDispose = onDispose
    }

    var viewController: PlatformViewController {
        if let page { return page }
        let controller = makePage()
        page = controller
        return controller
    }

    func presentDialog(host: PlatformViewController, popRoute: @escaping () -> Void) {
        let presenter = dialog ?? makeDialog()
        dialog = presenter
        presenter.present(from: host, popRoute: popRoute)
    }

    func dismissDialog() {
        dialog?.dismiss()
    }

    func releasePage() {
        guard page != nil else { return }
        page = nil
        #if os(macOS)
        // As the page: the dialog the page took the place of fed its window's toolbar too, and would come back without
        // its title and X. One that only stepped aside under another page keeps its presenter, which renews its
        // controller only when it had a toolbar (`NativeSheetPresenter.present`), so one with its own header keeps
        // its scroll position.
        dialog = nil
        #endif
    }

    func dispose() {
        dismissDialog()
        onDispose()
    }
}
