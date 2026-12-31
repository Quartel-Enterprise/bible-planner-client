import Observation
import Shared
import SwiftUI
#if os(iOS)
import UIKit
#else
import AppKit
#endif

/// The main route's tabs, mirrored from `MainNavRouteDestination` so each maps to its text and SF Symbol.
enum RootTab: Hashable {
    case plans
    case books
    case episodes
    case profile

    init?(route: Any) {
        switch route {
        case is MainNavRouteDestinationPlans: self = .plans
        case is MainNavRouteDestinationBooks: self = .books
        case is MainNavRouteDestinationEpisodes: self = .episodes
        case is MainNavRouteDestinationProfile: self = .profile
        default: return nil
        }
    }

    var destination: any MainNavRouteDestination {
        switch self {
        case .plans: MainNavRouteDestinationPlans.shared
        case .books: MainNavRouteDestinationBooks.shared
        case .episodes: MainNavRouteDestinationEpisodes.shared
        case .profile: MainNavRouteDestinationProfile.shared
        }
    }

    /// The symbols the shared main screen gives the iOS tab bar; the tab bar fills the selected one.
    var symbol: String {
        switch self {
        case .plans: "calendar"
        case .books: "book"
        case .episodes: "play.tv"
        case .profile: "person.crop.circle"
        }
    }
}

struct NativeRootText: LocalizedStringTable {
    static let table = "NativeRoot"

    let localization: NativeLocalization

    /// Each tab is named by its screen's title, so the tab bar and the screen never disagree.
    func tabTitle(_ tab: RootTab) -> String {
        switch tab {
        case .plans: localization.text("title", table: "ReadingPlan")
        case .books: localization.text("title", table: "Books")
        case .episodes: localization.text("title", table: "Episodes")
        case .profile: localization.text("title", table: "Profile")
        }
    }
}

/// Keeps the main screen's ViewModel and the tabs' screens, each built the first time its tab shows and kept while the
/// main route stays, as the Compose main screen keeps each tab's entry.
@Observable
final class NativeRootTabsModel {
    private(set) var selected: RootTab = .plans
    /// The tabs the shared main screen lists, in its order. Episodes plays on every Apple platform, so it starts listed
    /// and the bar doesn't grow a tab once the shared list arrives.
    private(set) var tabs: [RootTab] = [.plans, .books, .episodes, .profile]
    /// Whether a page covers the tabs on the Mac, where the tabs then leave the window's bar to it (`PageCover`).
    var isCovered = false
    /// The signed in account's photo, which the Profile tab shows instead of its symbol.
    let profilePhoto = ProfileTabPhoto()
    /// Whether the callout to get the phone app shows at the end of the Mac's sidebar; a phone never lists it.
    private(set) var isMobileAppCalloutVisible = false
    /// The root's mini player over the tabs, which their content keeps clear of as safe area.
    private(set) var miniPlayerInset: CGFloat = 0
    /// The mini player's model, for the tab bar's accessory (`ListeningMiniPlayerTabAccessory`).
    @ObservationIgnored var miniPlayer: ListeningMiniPlayerOverlayModel?

    @ObservationIgnored private let connection: ViewModelConnection<MainScreenViewModel>
    @ObservationIgnored private let screenFactory: NativeScreenFactory
    @ObservationIgnored private let onTabShown: (RootTab) -> Void
    @ObservationIgnored private var screens: [RootTab: any NativeScreen] = [:]
    /// How far each tab's bottom is covered by the tab bar and the home indicator, in points.
    @ObservationIgnored private var bottomInsets: [RootTab: CGFloat] = [:]
    /// How wide each tab's content is once the sidebar and the window's safe area are left out, in points (the Mac).
    @ObservationIgnored private var contentWidths: [RootTab: CGFloat] = [:]
    /// Where each tab's content sits across the window, its left and right edges in points (the Mac), which leave the
    /// sidebar's room on the leading side.
    @ObservationIgnored private var contentEdges: [RootTab: ClosedRange<CGFloat>] = [:]
    /// Runs on a click on a tab in the Mac's sidebar while a page covers the tabs, so the root brings them back.
    @ObservationIgnored var onSelectWhileCovered: (() -> Void)?
    /// Runs when the shown tab's bottom inset or content width changes, so the root moves its snackbar and card above
    /// the tab bar and beside the Mac's sidebar.
    @ObservationIgnored var onBottomInsetChange: (() -> Void)?

    #if os(macOS)
    /// The title each tab gives the window; the shown one's is the window's while no page covers the tabs.
    @ObservationIgnored private var windowTitles: [RootTab: PageWindowTitle] = [:]
    /// Runs when a tab's title or the shown tab changes.
    @ObservationIgnored var onWindowTitleChange: (() -> Void)?
    #endif

    init(screenFactory: NativeScreenFactory, onTabShown: @escaping (RootTab) -> Void) {
        self.screenFactory = screenFactory
        self.onTabShown = onTabShown
        connection = ViewModelConnection { try NativeViewModels.shared.createMain() }
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] items in
                    let models = items.compactMap { $0 as? MainNavigationItemModel<AnyObject> }
                    self?.showTabs(models.compactMap { RootTab(route: $0.route) })
                    let profileIcon = items
                        .compactMap { ($0 as? MainNavigationItemModel<AnyObject>)?.presentationModel.icon }
                        .compactMap { $0 as? MainNavigationIconProfile }
                        .first
                    guard let profileIcon else { return }
                    self?.profilePhoto.show(profileIcon.avatar)
                },
                viewModel.actionWatcher.observe { [weak self] action in
                    guard let switchTab = action as? MainScreenUiActionNavigateToBottomRoute,
                          let tab = RootTab(route: switchTab.route),
                          self?.tabs.contains(tab) == true else { return }
                    self?.show(tab)
                },
            ]
        }
        #if os(macOS)
        // Only the Mac's sidebar draws the callout, so a phone keeps no watch on it.
        connection.watch { viewModel in
            [
                viewModel.mobileAppCalloutWatcher.observe { [weak self] isVisible in
                    self?.isMobileAppCalloutVisible = isVisible.boolValue
                },
            ]
        }
        #endif
        onTabShown(selected)
    }

    /// A tap on a tab: it shows at once, and the ViewModel tracks the click and confirms the switch.
    func select(_ tab: RootTab) {
        if isCovered {
            onSelectWhileCovered?()
        }
        show(tab)
        connection.viewModel?.onEvent(event: MainScreenUiEventBottomNavItemClicked(route: tab.destination))
    }

    /// A click on the sidebar's callout: the ViewModel opens the sheet with the code and the stores.
    func openMobileApp() {
        connection.viewModel?.onEvent(event: MainScreenUiEventMobileAppCalloutClicked.shared)
    }

    /// The callout's X: the ViewModel hides it for good, and the Profile tab keeps a row that opens the same sheet.
    func dismissMobileAppCallout() {
        connection.viewModel?.onEvent(event: MainScreenUiEventMobileAppCalloutDismissed.shared)
    }

    func screen(for tab: RootTab) -> any NativeScreen {
        if let screen = screens[tab] { return screen }
        let screen: any NativeScreen
        switch tab {
        case .plans: screen = screenFactory.createReadingPlanScreen()
        case .books: screen = screenFactory.createBooksScreen()
        case .episodes: screen = screenFactory.createEpisodesScreen()
        case .profile: screen = screenFactory.createProfileScreen()
        }
        screens[tab] = screen
        #if os(iOS)
        screen.viewController.additionalSafeAreaInsets.bottom = miniPlayerInset
        #endif
        return screen
    }

    func setMiniPlayerInset(_ inset: CGFloat) {
        guard miniPlayerInset != inset else { return }
        miniPlayerInset = inset
        #if os(iOS)
        // A UIKit screen in the tab ignores SwiftUI's safe area, so it gets the room as its own.
        for screen in screens.values {
            screen.viewController.additionalSafeAreaInsets.bottom = inset
        }
        #endif
    }

    /// The shown tab's bottom inset: the tab bar's height on narrow windows, only the home indicator where the tabs
    /// sit at the top, and none on the Mac, whose tabs sit in the sidebar.
    var bottomInset: CGFloat {
        // Every tab sits over the same tab bar, so a tab shown for the first time takes another tab's inset until its
        // own arrives.
        bottomInsets[selected] ?? bottomInsets.values.first ?? 0
    }

    func reportBottomInset(_ inset: CGFloat, for tab: RootTab) {
        guard bottomInsets[tab] != inset else { return }
        bottomInsets[tab] = inset
        if tab == selected {
            onBottomInsetChange?()
        }
    }

    /// The shown tab's content width, nil until a tab reports one (only the Mac does, for its sidebar).
    var contentWidth: CGFloat? {
        contentWidths[selected] ?? contentWidths.values.first
    }

    func reportContentWidth(_ width: CGFloat, for tab: RootTab) {
        guard contentWidths[tab] != width else { return }
        contentWidths[tab] = width
        if tab == selected {
            onBottomInsetChange?()
        }
    }

    /// How wide the Mac's sidebar is beside the shown tab in a window `windowWidth` wide, nil until a tab reports where
    /// its content sits (only the Mac does). The room the content leaves on its leading side: the left, or the right in
    /// a right-to-left language. Not the other side, where a book beside the list or a profile screen narrows it.
    func sidebarWidth(inWindowWidth windowWidth: CGFloat, isRightToLeft: Bool) -> CGFloat? {
        guard let edges = contentEdges[selected] ?? contentEdges.values.first else { return nil }
        return max(isRightToLeft ? windowWidth - edges.upperBound : edges.lowerBound, 0)
    }

    func reportContentEdges(_ edges: ClosedRange<CGFloat>, for tab: RootTab) {
        guard contentEdges[tab] != edges else { return }
        contentEdges[tab] = edges
        if tab == selected {
            onBottomInsetChange?()
        }
    }

    #if os(macOS)
    var shownWindowTitle: PageWindowTitle {
        windowTitle(for: selected)
    }

    func windowTitle(for tab: RootTab) -> PageWindowTitle {
        if let title = windowTitles[tab] { return title }
        let title = PageWindowTitle()
        title.onChange = { [weak self] in self?.onWindowTitleChange?() }
        windowTitles[tab] = title
        return title
    }
    #endif

    func clear() {
        profilePhoto.clear()
        screens.values.forEach { $0.dispose() }
        screens = [:]
        connection.clear()
    }

    /// Follows the shared tab list. It is fixed per platform and lists every tab on Apple's, so the selected tab
    /// never leaves it.
    private func showTabs(_ newTabs: [RootTab]) {
        guard !newTabs.isEmpty, newTabs != tabs else { return }
        tabs = newTabs
    }

    private func show(_ tab: RootTab) {
        guard tab != selected else { return }
        selected = tab
        onTabShown(tab)
        onBottomInsetChange?()
        #if os(macOS)
        onWindowTitleChange?()
        #endif
    }
}

/// The main route drawn by SwiftUI: the system tab bar over the tabs' SwiftUI screens.
struct NativeRootTabsView: View {
    let model: NativeRootTabsModel
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = NativeRootText(localization: localization)
        TabView(selection: selection) {
            ForEach(model.tabs, id: \.self) { rootTab in
                tab(rootTab, strings: strings)
            }
        }
        #if os(macOS)
        // The Mac's tabs in the sidebar, the Mac's counterpart of a navigation rail, as in Blitz Split, instead of
        // segments in the toolbar.
        .tabViewStyle(.sidebarAdaptable)
        .tabViewSidebarBottomBar {
            if model.isMobileAppCalloutVisible {
                MobileAppSidebarCallout(
                    strings: strings,
                    onOpen: model.openMobileApp,
                    onDismiss: model.dismissMobileAppCallout
                )
            }
        }
        // Under a page the tabs stay in the window with their state, and their `pageBar`s leave the window's bar to it.
        .environment(\.isPageCovered, model.isCovered)
        #else
        .modifier(ListeningMiniPlayerTabAccessory(model: model.miniPlayer))
        #endif
        .followingAppLanguage($localization)
    }

    private func tab(_ tab: RootTab, strings: NativeRootText) -> some TabContent<RootTab> {
        SwiftUI.Tab(value: tab) {
            ZStack {
                // The tab's safe area ends above the tab bar, which the root's snackbar and card stay above.
                GeometryReader { proxy in
                    Color.clear.onChange(of: proxy.safeAreaInsets.bottom, initial: true) { _, inset in
                        model.reportBottomInset(inset, for: tab)
                    }
                    #if os(macOS)
                    // The sidebar takes the leading side, so the root keeps its snackbar and card beside it.
                    .onChange(of: proxy.size.width - proxy.safeAreaInsets.leading - proxy.safeAreaInsets.trailing, initial: true) { _, width in
                        model.reportContentWidth(width, for: tab)
                    }
                    #endif
                }
                .ignoresSafeArea()
                NativeTabScreenView(tab: tab, model: model)
                    #if os(iOS)
                    .ignoresSafeArea()
                    #endif
            }
        } label: {
            Label {
                Text(strings.tabTitle(tab))
            } icon: {
                if tab == .profile, let photo = model.profilePhoto.image {
                    Image(platformImage: photo)
                        .renderingMode(.original)
                } else {
                    Image(systemName: tab.symbol)
                }
            }
        }
    }

    private var selection: Binding<RootTab> {
        Binding(
            get: { model.selected },
            set: { tab in model.select(tab) }
        )
    }
}

#if os(macOS)
/// The callout at the end of the Mac's sidebar, the one place every tab shows without taking room from its content:
/// it opens the sheet to get the phone app, and its X hides it for good. Two buttons side by side, so each has its own
/// name for VoiceOver. The sidebar is narrow, so the invitation alone shows, on up to two lines.
private struct MobileAppSidebarCallout: View {
    let strings: NativeRootText
    let onOpen: () -> Void
    let onDismiss: () -> Void

    var body: some View {
        HStack(alignment: .top, spacing: 2) {
            Button(action: onOpen) {
                Text(strings.text("mobile_app_callout_title"))
                    .font(.callout.weight(.medium))
                    .multilineTextAlignment(.leading)
                    .lineLimit(2)
                    .fixedSize(horizontal: false, vertical: true)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            Button(action: onDismiss) {
                Image(systemName: "xmark")
                    .font(.caption2.weight(.semibold))
                    .foregroundStyle(.secondary)
                    .frame(width: 18, height: 18)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(strings.text("mobile_app_callout_dismiss"))
            .help(strings.text("mobile_app_callout_dismiss"))
        }
        .padding(.leading, 10)
        .padding(.trailing, 6)
        .padding(.vertical, 8)
        .background(.quaternary.opacity(0.5), in: RoundedRectangle(cornerRadius: 10))
        .padding(.horizontal, 8)
        .padding(.bottom, 8)
    }
}
#endif

#if os(iOS)
/// Hosts a tab's screen, built when its view is first needed; the model keeps and disposes it.
private struct NativeTabScreenView: UIViewControllerRepresentable {
    let tab: RootTab
    let model: NativeRootTabsModel

    func makeUIViewController(context: Context) -> UIViewController {
        model.screen(for: tab).viewController
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
#else
/// Draws a tab's SwiftUI view in the TabView itself (`SwiftUITabScreen.rootView`), built when its view is first
/// needed; the model keeps and disposes it.
private struct NativeTabScreenView: View {
    let tab: RootTab
    let model: NativeRootTabsModel

    var body: some View {
        NavigationStack {
            rootView
        }
        // A Mac Form defaults to columns, centered in the page; grouped lays it out from the top as Settings does.
        .formStyle(.grouped)
        .environment(\.pageWindowTitle, model.windowTitle(for: tab))
        .safeAreaPadding(.bottom, model.miniPlayerInset)
        // The sidebar takes the leading side, so the root keeps the pages beside it.
        .onGeometryChange(for: ClosedRange<CGFloat>.self) { proxy in
            let frame = proxy.frame(in: .global)
            return frame.minX...max(frame.minX, frame.maxX)
        } action: { edges in
            model.reportContentEdges(edges, for: tab)
        }
        // Under a page beside the sidebar the tab stays, with its state, out of sight, of the pointer and of VoiceOver.
        .opacity(model.isCovered ? 0 : 1)
        .allowsHitTesting(!model.isCovered)
        .accessibilityHidden(model.isCovered)
    }

    private var rootView: AnyView? {
        guard let screen = model.screen(for: tab) as? SwiftUITabScreen else {
            // Why: the Mac draws a tab only from a `SwiftUITabScreen`'s view; any other screen would leave it blank.
            assertionFailure("The \(tab) tab's screen isn't a SwiftUITabScreen")
            dlog("The \(tab) tab's screen isn't a SwiftUITabScreen", tag: "NATIVE_ROOT")
            return nil
        }
        return screen.rootView
    }
}
#endif
