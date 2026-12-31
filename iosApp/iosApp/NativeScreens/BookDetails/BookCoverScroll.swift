import Observation
import SwiftUI

/// Follows the scroll of a book's page for the cover at its top. Apart from the page, so a frame of the scroll draws
/// only the cover again.
@Observable
final class BookCoverScroll {
    /// How far the page is from its top, below zero while it is pulled down.
    private(set) var scrolled: CGFloat = 0
    /// Whether the cover shrank into its thumbnail.
    private(set) var isFolded = false
    /// `isFolded` for the window's toolbar, a turn of the run loop later: a resize folds the cover in the middle of a
    /// layout, where AppKit throws when the toolbar changes.
    private(set) var isFoldedInToolbar = false
    private(set) var isAtTop = true
    /// At the top but for the margin a list keeps over its first row, which scrolling back to that row leaves out.
    private(set) var isNearTop = true
    private(set) var geometry: BookCoverGeometry?
    /// What the passage and the big name take under the cover: once they are gone, the name shows in the bar.
    var headingHeight: CGFloat = 0
    /// Whether the list let go of the row under the cover, too far to be on screen. A Mac's list keeps the height that row
    /// had, so after a resize the scroll alone can place the page higher than it is.
    @ObservationIgnored var isRowGone = false {
        didSet { refreshFold() }
    }
    /// The symbol of the navigation bar's back button, in the window.
    var backButton: CGRect?

    var isAtRest: Bool {
        abs(scrolled) < 1
    }

    func update(scrolled: CGFloat) {
        guard scrolled != self.scrolled else { return }
        self.scrolled = scrolled
        let isAtTop = scrolled <= 1
        if isAtTop != self.isAtTop { self.isAtTop = isAtTop }
        let isNearTop = scrolled <= Self.topMargin
        if isNearTop != self.isNearTop { self.isNearTop = isNearTop }
        refreshFold()
    }

    func update(geometry: BookCoverGeometry?) {
        guard geometry != self.geometry else { return }
        self.geometry = geometry
        refreshFold()
    }

    private static let topMargin: CGFloat = 44

    private func refreshFold() {
        let isFolded = geometry.map { isRowGone || $0.isFolded(scrolled: scrolled, wasFolded: isFolded) } ?? false
        guard isFolded != self.isFolded else { return }
        self.isFolded = isFolded
        DispatchQueue.main.async { [weak self] in
            guard let self, isFoldedInToolbar != self.isFolded else { return }
            isFoldedInToolbar = self.isFolded
        }
    }
}
