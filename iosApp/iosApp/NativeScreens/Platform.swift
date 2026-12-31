import Shared
import SwiftUI
#if os(iOS)
import UIKit
#else
import AppKit
#endif

// The iOS and macOS apps compile the same SwiftUI screens: UIKit hosts them on iOS and AppKit on macOS. These names
// stand for whichever one the app is built for, so a screen only branches where the two platforms differ in behavior.

#if os(iOS)
typealias PlatformViewController = UIViewController
typealias PlatformHostingController<Content: View> = UIHostingController<Content>
typealias PlatformView = UIView
typealias PlatformPanGestureRecognizer = UIPanGestureRecognizer
typealias PlatformEdgeInsets = UIEdgeInsets
typealias PlatformImage = UIImage
typealias PlatformFont = UIFont
typealias PlatformColor = UIColor
#else
typealias PlatformViewController = NSViewController
typealias PlatformHostingController<Content: View> = NSHostingController<Content>
typealias PlatformView = NSView
typealias PlatformPanGestureRecognizer = NSPanGestureRecognizer
typealias PlatformEdgeInsets = NSEdgeInsets
typealias PlatformImage = NSImage
typealias PlatformFont = NSFont
typealias PlatformColor = NSColor

/// A view whose origin is its top left corner, as UIKit's, so the root lays its views out from the top down on both.
final class FlippedView: NSView {
    override var isFlipped: Bool {
        true
    }
}

extension NSFont {
    /// UIKit's line height, which AppKit doesn't name: the distance between two baselines without extra spacing.
    var lineHeight: CGFloat {
        ascender - descender + leading
    }
}

extension Color {
    /// The shared screens name their backgrounds and fills by UIKit's semantic colors; these are AppKit's closest.
    init(uiColor: NSColor) {
        self.init(nsColor: uiColor)
    }
}

extension NSColor {
    static var systemBackground: NSColor { .windowBackgroundColor }
    static var secondarySystemBackground: NSColor { .controlBackgroundColor }
    static var systemGroupedBackground: NSColor { .windowBackgroundColor }
    static var secondarySystemGroupedBackground: NSColor { .controlBackgroundColor }
    static var separator: NSColor { .separatorColor }
    static var tertiaryLabel: NSColor { .tertiaryLabelColor }
}
#endif

extension PlatformViewController {
    /// Adds `child` with its view, over the other subviews of `container` (this controller's view by default), or
    /// below `sibling`.
    func embed(_ child: PlatformViewController, in container: PlatformView? = nil, below sibling: PlatformView? = nil) {
        addChild(child)
        let container: PlatformView = container ?? view
        #if os(iOS)
        if let sibling {
            container.insertSubview(child.view, belowSubview: sibling)
        } else {
            container.addSubview(child.view)
        }
        child.didMove(toParent: self)
        #else
        if let sibling {
            container.addSubview(child.view, positioned: .below, relativeTo: sibling)
        } else {
            container.addSubview(child.view)
        }
        #endif
    }

    /// Removes a child `embed` added, with its view.
    func unembed(_ child: PlatformViewController) {
        #if os(iOS)
        child.willMove(toParent: nil)
        #endif
        child.view.removeFromSuperview()
        child.removeFromParent()
    }
}

extension PlatformView {
    /// Lays the view out again on the next pass.
    func invalidateLayout() {
        #if os(iOS)
        setNeedsLayout()
        #else
        needsLayout = true
        #endif
    }

    var isRightToLeft: Bool {
        #if os(iOS)
        effectiveUserInterfaceLayoutDirection == .rightToLeft
        #else
        userInterfaceLayoutDirection == .rightToLeft
        #endif
    }
}

extension Image {
    init(platformImage: PlatformImage) {
        #if os(iOS)
        self.init(uiImage: platformImage)
        #else
        self.init(nsImage: platformImage)
        #endif
    }
}

extension View {
    /// The navigation bar's small title. The Mac has no large titles: the window's toolbar shows the title.
    func inlineNavigationTitle() -> some View {
        #if os(iOS)
        navigationBarTitleDisplayMode(.inline)
        #else
        self
        #endif
    }

    /// The Mac layout of a SwiftUI `.sheet`, which inherits neither the form style nor a size from the page that shows
    /// it: a form would lay out in columns, and a list or a form would shrink to nothing.
    func macSheet(idealWidth: CGFloat = 400, minHeight: CGFloat = 300, idealHeight: CGFloat) -> some View {
        #if os(macOS)
        formStyle(.grouped)
            .frame(minWidth: 360, idealWidth: idealWidth, minHeight: minHeight, idealHeight: idealHeight)
        #else
        self
        #endif
    }

    /// The navigation title of a screen the root presents as a sheet. On the Mac it also names the sheet's window:
    /// SwiftUI gives that window only a title that changes while it shows, so one there from the start would leave it
    /// "Untitled".
    func sheetNavigationTitle(_ title: String) -> some View {
        #if os(iOS)
        navigationTitle(title)
        #else
        modifier(SheetNavigationTitle(title: title))
        #endif
    }

    func largeNavigationTitle() -> some View {
        #if os(iOS)
        navigationBarTitleDisplayMode(.large)
        #else
        self
        #endif
    }

    /// A list row that stands as a card. iOS's grouped list already draws every section as one. The Mac's inset list
    /// draws plain rows, so there the row gets the fill a Mac panel uses, for content that is a summary and not a
    /// row of a table.
    @ViewBuilder
    func cardListRow() -> some View {
        #if os(iOS)
        self
        #else
        padding(.horizontal, 12)
            .padding(.vertical, 6)
            // The background fills the list from edge to edge; the card keeps the margin of the rows' content.
            .listRowBackground(
                RoundedRectangle(cornerRadius: 10)
                    .fill(.fill.quaternary)
                    .padding(.horizontal, 16)
            )
            .listRowSeparator(.hidden)
        #endif
    }

    /// Closer list sections where the screen is short, as on an iPhone on its side.
    @ViewBuilder
    func compactListSections(_ isCompact: Bool) -> some View {
        #if os(iOS)
        listSectionSpacing(isCompact ? .compact : .default)
        #else
        self
        #endif
    }

    @ViewBuilder
    func navigationTitleSize(isLarge: Bool) -> some View {
        if isLarge {
            largeNavigationTitle()
        } else {
            inlineNavigationTitle()
        }
    }

    /// iOS's inset grouped list; the Mac draws its inset list, which groups its sections the same way.
    func groupedList() -> some View {
        #if os(iOS)
        listStyle(.insetGrouped)
        #else
        listStyle(.inset)
        #endif
    }
}

extension View {
    /// Centers a list's content in a column of at most `maxWidth` on a wide screen. As safe area padding, which adds
    /// to the list's own margins: a content margin replaces them, so a zero would take a grouped list's inset away.
    func readableColumn(maxWidth: CGFloat, isEnabled: Bool = true) -> some View {
        modifier(ReadableColumn(maxWidth: maxWidth, isEnabled: isEnabled))
    }
}

private struct ReadableColumn: ViewModifier {
    let maxWidth: CGFloat
    let isEnabled: Bool

    /// The padding, not the width, so a resize below the column's width doesn't redraw the list.
    @State private var padding: CGFloat = 0

    func body(content: Content) -> some View {
        content
            .safeAreaPadding(.horizontal, isEnabled ? padding : 0)
            .onGeometryChange(for: CGFloat.self) { geometry in
                max(((geometry.size.width - maxWidth) / 2).rounded(), 0)
            } action: { padding in
                self.padding = padding
            }
    }
}

extension ToolbarItemPlacement {
    /// The navigation bar's leading side on iOS, and the toolbar's leading side on the Mac.
    static var leadingBar: ToolbarItemPlacement {
        #if os(iOS)
        .topBarLeading
        #else
        .navigation
        #endif
    }

    /// The navigation bar's trailing side on iOS, and the toolbar's trailing side on the Mac.
    static var trailingBar: ToolbarItemPlacement {
        #if os(iOS)
        .topBarTrailing
        #else
        .primaryAction
        #endif
    }
}

extension SearchFieldPlacement {
    /// Always shown under the navigation bar on iOS, and in the window's toolbar on the Mac.
    static var alwaysShown: SearchFieldPlacement {
        #if os(iOS)
        .navigationBarDrawer(displayMode: .always)
        #else
        .toolbar
        #endif
    }
}

/// What the screens hand to the system: links, the clipboard and the share sheet.
enum PlatformActions {
    /// Opens `url`; `onFailure` tells when no app takes it, as an email address without an email app.
    static func open(_ url: URL, onFailure: (() -> Void)? = nil) {
        #if os(iOS)
        UIApplication.shared.open(url, options: [:]) { isOpen in
            if !isOpen { onFailure?() }
        }
        #else
        if !NSWorkspace.shared.open(url) { onFailure?() }
        #endif
    }

    /// The app's own page of the system's notification settings.
    static func openNotificationSettings() {
        #if os(iOS)
        guard let url = URL(string: UIApplication.openNotificationSettingsURLString) else { return }
        #else
        // The Mac's Notifications settings pane; the app has no page of its own there until it asks once.
        guard let url = URL(string: "x-apple.systempreferences:com.apple.Notifications-Settings.extension") else {
            return
        }
        #endif
        open(url)
    }

    static func copy(_ text: String) {
        #if os(iOS)
        UIPasteboard.general.string = text
        #else
        NSPasteboard.general.clearContents()
        NSPasteboard.general.setString(text, forType: .string)
        #endif
    }

    /// The shared share sheet the Compose screens open, over the topmost screen.
    static func share(message: String, imageBytes: KotlinByteArray?) {
        #if os(iOS)
        ShareUtils_iosKt.shareContent(message: message, imageBytes: imageBytes)
        #else
        ShareUtils_macosKt.shareContent(message: message, imageBytes: imageBytes)
        #endif
    }

    /// Shares an image the screen already decoded, without reading and decoding it again.
    static func share(message: String, image: PlatformImage) {
        #if os(iOS)
        ShareUtils_iosKt.shareContent(message: message, image: image)
        #else
        ShareUtils_macosKt.shareContent(message: message, image: image)
        #endif
    }
}

/// A picker's segments. On iOS they fall back to a menu when they don't fit on one line. On the Mac they are always
/// segments, with the label hidden from view (VoiceOver still reads it) so they fit a narrow pane: `ViewThatFits`
/// measuring an AppKit segmented control inside a List row re-enters SwiftUI's accessibility graph while it updates,
/// and the main thread loops in an AttributeGraph cycle for good whenever an accessibility client (VoiceOver, an
/// automation tool) is running, leaving the screen on its spinner.
struct AdaptiveSegmentedPicker<Content: View>: View {
    /// The picker, told whether it is drawn as a menu, whose options carry icons while a segment shows text alone.
    @ViewBuilder let picker: (_ isMenu: Bool) -> Content

    var body: some View {
        #if os(macOS)
        picker(false)
            .pickerStyle(.segmented)
            .labelsHidden()
        #else
        ViewThatFits(in: .horizontal) {
            picker(false)
                .pickerStyle(.segmented)
            picker(true)
                .pickerStyle(.menu)
        }
        #endif
    }
}

/// A picker's option: its title, with the icon where the picker is a menu.
struct PickerOptionLabel: View {
    let title: String
    let systemImage: String
    let isMenu: Bool

    var body: some View {
        if isMenu {
            Label(title, systemImage: systemImage)
        } else {
            Text(title)
        }
    }
}

/// A layout a screen switches to from a width of its own (a column beside its content, two columns). The screen keeps
/// whether it is that wide, not the width, so a resize that doesn't cross the threshold doesn't redraw it.
enum WideLayout {
    /// A first guess before the screen is measured, so its first frame already has the layout the first measure
    /// confirms: the device's screen on iOS, where a page spans it, and the app's window less its sidebar on the Mac.
    static func isLikely(atLeast minWidth: CGFloat) -> Bool {
        #if os(iOS)
        UIScreen.main.bounds.width >= minWidth
        #else
        (NSApplication.shared.mainWindow?.frame.width ?? 0) - macSidebarWidth >= minWidth
        #endif
    }

    #if os(macOS)
    /// About the width of the window's tab sidebar, which a screen doesn't get.
    private static let macSidebarWidth: CGFloat = 220
    #endif
}

extension ImageRenderer {
    /// The rendered image as PNG. AppKit encodes the rendered bitmap directly, without a TIFF of it first.
    @MainActor
    var pngData: Data? {
        #if os(iOS)
        uiImage?.pngData()
        #else
        cgImage.flatMap { NSBitmapImageRep(cgImage: $0).representation(using: .png, properties: [:]) }
        #endif
    }
}

/// A SwiftUI screen the root shows as a page, with the screen's title and toolbar items in a bar. On iOS that is a
/// UIKit navigation controller. On the Mac the window draws the bar: the hosting controller hands it the screen's
/// title and toolbar items. The exception is a tab, which `SwiftUITabScreen` hosts in a NavigationStack instead.
///
/// `bridgesToWindow` false keeps a Mac screen out of the window's bar for good: one that can sit in a pane beside
/// another draws its own header instead, since the window has one toolbar for every pane.
func makePageController(
    rootView: some View,
    prefersLargeTitles: Bool = false,
    bridgesToWindow: Bool = true
) -> PlatformViewController {
    #if os(iOS)
    let navigationController = UINavigationController(rootViewController: UIHostingController(rootView: rootView))
    navigationController.navigationBar.prefersLargeTitles = prefersLargeTitles
    return navigationController
    #else
    if !bridgesToWindow {
        let controller = NSHostingController(rootView: AnyView(rootView))
        controller.sceneBridgingOptions = []
        return controller
    }
    let cover = PageCover()
    let controller = PageHostingController(
        // A Mac Form defaults to columns, centered in the page; grouped lays it out from the top as Settings does.
        rootView: AnyView(CoverableContent(cover: cover) { NavigationStack { rootView } }.formStyle(.grouped)),
        cover: cover
    )
    controller.sceneBridgingOptions = [.title, .toolbars]
    return controller
    #endif
}

#if os(macOS)
private struct SheetNavigationTitle: ViewModifier {
    let title: String
    @Environment(\.setSheetWindowTitle) private var setSheetWindowTitle

    func body(content: Content) -> some View {
        content
            .navigationTitle(title)
            .onChange(of: title, initial: true) { setSheetWindowTitle?(title) }
    }
}

extension EnvironmentValues {
    /// Names the window of the sheet the screen is in (`SheetHostingController.sheet`), nil outside one.
    @Entry var setSheetWindowTitle: ((String) -> Void)?
}

/// Whether a page sits under the one on top. The root keeps a covered page in the window, hidden, rather than taking
/// it out: a hosting view that fed the window's toolbar, left and came back crashes AppKit (SwiftUI removes a toolbar
/// observer it registered on a toolbar since replaced). A hidden view still feeds the bar, so the page's `pageBar`
/// drops its title and items while it's covered.
@Observable
final class PageCover {
    var isCovered = false
    /// A screen beside the Episodes or Books list leaves the window's bar to the list, though it is on screen.
    var isBarSuppressed = false
}

/// A page's hosting controller, with the switch that takes its bar away while another page covers it.
final class PageHostingController: NSHostingController<AnyView> {
    let cover: PageCover

    init(rootView: AnyView, cover: PageCover) {
        self.cover = cover
        super.init(rootView: rootView)
    }

    @available(*, unavailable)
    @MainActor dynamic required init?(coder: NSCoder) {
        fatalError("init(coder:) is not supported")
    }
}

/// The page's content, told whether another page covers it, so its `pageBar` leaves the window's bar meanwhile.
private struct CoverableContent<Content: View>: View {
    let cover: PageCover
    @ViewBuilder let content: () -> Content

    var body: some View {
        content()
            .environment(\.isPageCovered, cover.isCovered)
            .environment(\.isPageBarSuppressed, cover.isBarSuppressed)
            .environment(\.keepsWindowTitle, true)
    }
}

extension EnvironmentValues {
    /// Whether the screen's title is the window's while its bar is there: a page the root shows, or the selected tab.
    /// The tab view may keep the tabs it hides, and each would claim the title.
    @Entry var keepsWindowTitle = false
}

extension PageBarBase {
    /// Stands in for SwiftUI's own on a page's bar, so the page keeps the window's title (`WindowTitleKeeper`).
    func navigationTitle(_ title: String) -> some View {
        modifier(PageTitle(title: title))
    }
}

private struct PageTitle: ViewModifier {
    let title: String
    @Environment(\.keepsWindowTitle) private var keepsWindowTitle

    func body(content: Content) -> some View {
        content
            .navigationTitle(title)
            .background {
                if keepsWindowTitle {
                    WindowTitleKeeper(title: title)
                }
            }
    }
}

/// Puts the page's title back when the window takes another one. SwiftUI remembers the title of a `.sheet` that closed
/// through its own buttons, and gives it to the window over the title of every page that opens after it.
private struct WindowTitleKeeper: NSViewRepresentable {
    let title: String

    func makeNSView(context _: Context) -> KeeperView {
        KeeperView()
    }

    func updateNSView(_ view: KeeperView, context _: Context) {
        view.title = title
    }

    final class KeeperView: NSView {
        var title = "" {
            didSet {
                if title != oldValue {
                    restoreTitleOnNextTurn()
                }
            }
        }

        private var observation: NSKeyValueObservation?

        override func viewDidMoveToWindow() {
            super.viewDidMoveToWindow()
            observation = window?.observe(\.title) { [weak self] _, _ in self?.restoreTitleOnNextTurn() }
            restoreTitleOnNextTurn()
        }

        /// Not at once: SwiftUI sets the title in a few steps, and only the last one counts.
        private func restoreTitleOnNextTurn() {
            DispatchQueue.main.async { [weak self] in
                // A page on its way out is hidden first, and the title is already another page's.
                guard let self, !self.isHiddenOrHasHiddenAncestor,
                      let window = self.window, window.title != self.title
                else { return }
                window.title = self.title
            }
        }
    }
}
#endif

extension EnvironmentValues {
    /// Whether another page covers this one on the Mac (`PageCover`), where its title, toolbar items and search field
    /// would otherwise stay in the window's bar under the page on top.
    @Entry var isPageCovered = false
    /// Whether a page on screen still leaves the window's bar to another (`PageCover.isBarSuppressed`), on the Mac.
    @Entry var isPageBarSuppressed = false
}

extension View {
    /// Applies a page's title, toolbar items and search field. `bar` gets the view to apply them to: the screen itself
    /// on iOS, and on the Mac an empty view behind it, which goes while another page covers this one. The screen keeps
    /// its state (its scroll position) under the page on top, and only its bar leaves the window's toolbar, the one
    /// toolbar every page in the window feeds.
    func pageBar<Bar: View>(@ViewBuilder _ bar: @escaping (PageBarBase<Self>) -> Bar) -> some View {
        #if os(macOS)
        background {
            PageBarCarrier(bar: bar)
        }
        #else
        bar(PageBarBase(content: self))
        #endif
    }
}

/// What a `pageBar` applies its modifiers to: the screen on iOS, keeping its type, and an empty view on the Mac.
struct PageBarBase<Content: View>: View {
    fileprivate let content: Content?

    var body: some View {
        if let content {
            content
        } else {
            Color.clear
        }
    }
}

#if os(macOS)
/// The empty view a page's bar hangs from on the Mac, there only while the page is on top.
private struct PageBarCarrier<Screen: View, Bar: View>: View {
    let bar: (PageBarBase<Screen>) -> Bar
    @Environment(\.isPageCovered) private var isPageCovered
    @Environment(\.isPageBarSuppressed) private var isPageBarSuppressed

    var body: some View {
        if !isPageCovered, !isPageBarSuppressed {
            bar(PageBarBase(content: nil))
        }
    }
}
#endif
