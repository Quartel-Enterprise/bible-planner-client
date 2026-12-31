import CoreGraphics

/// Where the wide cover of a book's page stands as the page scrolls, in points from the top leading corner of the
/// screen or the pane. `docs/cover-format.md` of bible-planner-media ("The top of the book's page") sets the measures.
struct BookCoverGeometry: Equatable {
    /// What the page has over its top, where the cover folds to.
    enum Bar: Equatable {
        /// The navigation bar, with the status bar over it: the cover goes behind both. The center of its back button,
        /// once known, places the thumbnail, since each system gives the bar another height.
        case navigation(backButton: CGPoint?)
        /// The page's own bar of the given height, floating on the cover.
        case pane(height: CGFloat)
        /// The window's toolbar, which the cover never goes under and which shows the thumbnail itself.
        case window
    }

    let bar: Bar
    /// The width of the page.
    let width: CGFloat
    /// Where the page's content starts, under its bar.
    let top: CGFloat
    /// Where the card starts, while the page is at its top.
    let cardTop: CGFloat
    /// The place the card has beside the name, across the page; nil on a narrow page, where the cover goes from edge to edge.
    let card: ClosedRange<CGFloat>?

    static let thumbnailSize = CGSize(width: 64, height: 36)
    static let cardMaxWidth: CGFloat = 400
    static let cardRatio: CGFloat = 16 / 9
    static let cardCornerRadius: CGFloat = 24
    private static let wideMinWidth: CGFloat = 600
    private static let edgeRatio: CGFloat = 4 / 3
    private static let navigationBarHeight: CGFloat = 44
    /// From the center of a round button of 44 to the thumbnail beside it.
    private static let buttonReach: CGFloat = 32
    private static let paneMargin: CGFloat = 16

    static func isWide(width: CGFloat) -> Bool {
        width >= wideMinWidth
    }

    var barTop: CGFloat {
        switch bar {
        case .navigation: 0
        case let .pane(height): top - height
        case .window: top
        }
    }

    var isUnderNavigationBar: Bool {
        if case .navigation = bar { return true }
        return false
    }

    /// The cover while the page is at its top.
    var cover: CGRect {
        guard let card else {
            return CGRect(x: 0, y: barTop, width: width, height: (width / Self.edgeRatio).rounded())
        }
        let width = card.upperBound - card.lowerBound
        return CGRect(x: card.lowerBound, y: cardTop, width: width, height: width / Self.cardRatio)
    }

    var cornerRadius: CGFloat {
        card == nil ? 0 : Self.cardCornerRadius
    }

    /// How far the page scrolls until nothing of the cover is left under the bar.
    var range: CGFloat {
        max(cover.maxY - top, 1)
    }

    /// It folds later than it unfolds, so a finger resting at the edge doesn't flip it back and forth.
    func isFolded(scrolled: CGFloat, wasFolded: Bool) -> Bool {
        scrolled / range > (wasFolded ? 0.66 : 0.74)
    }

    /// The cover before it folds: cut from above by what scrolled under the bar, and pulled down with the page.
    func open(scrolled: CGFloat) -> CGRect {
        let cover = cover
        let bottom = max(cover.maxY - scrolled, top)
        let y = card == nil ? cover.minY : max(cover.minY - scrolled, top)
        // Folded for long, the page leaves it no room at all: the thumbnail is then the least it opens to.
        let height = max(bottom - y, Self.thumbnailSize.height)
        return CGRect(x: cover.minX, y: y, width: cover.width, height: height)
    }

    /// The cover once folded, beside the back button.
    var thumbnail: CGRect {
        let middle: CGFloat
        let x: CGFloat
        switch bar {
        case let .navigation(backButton):
            let button = backButton ?? CGPoint(x: 38, y: top - Self.navigationBarHeight / 2)
            middle = button.y
            x = button.x + Self.buttonReach
        case let .pane(height):
            middle = top - height / 2
            x = Self.paneMargin
        case .window:
            middle = top - Self.navigationBarHeight / 2
            x = Self.paneMargin
        }
        return CGRect(origin: CGPoint(x: x, y: middle - Self.thumbnailSize.height / 2), size: Self.thumbnailSize)
    }
}
