import Shared
import SwiftUI

/// Hosts a SwiftUI tab body inside the tab bar; the root disposes it when the tab goes away for good.
final class SwiftUITabScreen: NativeScreen {
    let viewController: PlatformViewController
    #if os(macOS)
    /// The tab's SwiftUI view, which the Mac's TabView draws itself (`NativeRootTabsView`).
    let rootView: AnyView
    #endif
    private let onDispose: () -> Void

    /// `usesLargeTitle` is false for a tab that names itself in the tab bar alone and puts a control or the search
    /// field where its title would be.
    init(rootView: some View, usesLargeTitle: Bool = true, onDispose: @escaping () -> Void) {
        #if os(macOS)
        /*
         * Why: a hosting controller of its own, which the sidebar TabView takes out of the window and puts back as the
         * tabs switch, would feed the window's one toolbar, leave and come back, which crashes AppKit (`PageCover`).
         * The Mac root has no other host for a tab, so the controller stays empty.
         */
        self.rootView = AnyView(rootView)
        viewController = NSViewController(nibName: nil, bundle: nil)
        viewController.view = NSView()
        #else
        viewController = SwiftUITabScreen.makeController(rootView: rootView, usesLargeTitle: usesLargeTitle)
        #endif
        self.onDispose = onDispose
    }

    #if os(iOS)
    private static func makeController(rootView: some View, usesLargeTitle: Bool) -> PlatformViewController {
        if AppRootKind.current == .swiftUI {
            // The SwiftUI root hosts the tab inside its own TabView, where SwiftUI hands a UIKit navigation bar
            // neither the screen's title nor its toolbar, leaving an empty bar on top. A NavigationStack draws both,
            // with the large title the Compose root's navigation controller prefers.
            return UIHostingController(rootView: NavigationStack { rootView.navigationTitleSize(isLarge: usesLargeTitle) })
        }
        return makePageController(rootView: rootView, prefersLargeTitles: usesLargeTitle)
    }
    #endif

    func dispose() {
        onDispose()
    }
}
