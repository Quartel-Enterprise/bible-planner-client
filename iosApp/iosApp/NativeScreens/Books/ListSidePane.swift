import Observation
import SwiftUI

/// The book beside the Books list, or the series beside the Episodes list, on a wide window instead of over it. One
/// for the app, since the list and the item are separate screens the root lays out: the list closes the open item
/// before it opens another. Each list also marks its open item's row.
@Observable
final class ListSidePane {
    static let shared = ListSidePane()

    /// Pops the book beside the list; nil with none.
    @ObservationIgnored var closeOpenItem: (() -> Void)?
    /// The `BookId` name of the book beside the list, so a tap on its own row leaves it open. Set by the tap itself,
    /// before the root says whether the book is beside the list or over it.
    @ObservationIgnored var openItemId: String?
    /// The `BookId` name of the book the root draws beside the Books list, whose row is marked; nil for a series.
    var shownBookId: String?
    /// The same for the series beside the Episodes list; nil for a book.
    var shownSeriesId: String?

    /// Before the list opens `bookId`: the book beside it leaves first, unless it is that same book.
    func willOpen(bookId: String) -> Bool {
        if openItemId == bookId { return false }
        closeOpenItem?()
        // Already the open book for a second tap that comes before the root draws it.
        closeOpenItem = nil
        openItemId = bookId
        return true
    }

    private init() {}

    /// From this width a window shows the book beside the list, as the canvas draws an iPad on its side, an open
    /// iPhone Duo and a Mac window.
    private static let minWindowWidth: CGFloat = 840
    /// Shorter than this is an iPhone on its side, whose book page already lays out in two columns.
    private static let minWindowHeight: CGFloat = 500
    /// Below this width the window is shared in halves, as an open iPhone Duo.
    private static let halvesMaxWidth: CGFloat = 1000
    #if os(iOS)
    private static let listWidth: CGFloat = 380
    #else
    private static let listWidth: CGFloat = 300
    #endif
    /// The Mac's tab sidebar at its usual width.
    static let usualSidebarWidth: CGFloat = 220

    /// How wide the book's pane is in a window of this size, or nil where a book opens over the list.
    /// `sidebarWidth` is the Mac's tab sidebar, which stays beside the list; zero on iOS.
    static func paneWidth(windowSize: CGSize, sidebarWidth: CGFloat) -> CGFloat? {
        guard windowSize.width >= minWindowWidth, windowSize.height >= minWindowHeight else { return nil }
        #if os(iOS)
        if windowSize.width < halvesMaxWidth {
            return (windowSize.width / 2).rounded()
        }
        #endif
        // Never less than half the window, whatever the sidebar takes.
        return max(windowSize.width - listWidth - sidebarWidth, (windowSize.width / 2).rounded())
    }
}

/// A screen the root can show beside a list instead of over it, where it closes with an X rather than going back.
protocol BesideListScreen: AnyObject {
    /// What the list knows the screen's item by.
    var listItemId: String { get }
    func setBesideList(_ isBeside: Bool)
}
