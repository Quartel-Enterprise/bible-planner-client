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
    private(set) var isAtTop = true
    private(set) var geometry: BookCoverGeometry?
    /// What the passage and the big name take under the cover: once they are gone, the name shows in the bar.
    var headingHeight: CGFloat = 0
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
        refreshFold()
    }

    func update(geometry: BookCoverGeometry?) {
        guard geometry != self.geometry else { return }
        self.geometry = geometry
        refreshFold()
    }

    private func refreshFold() {
        let isFolded = geometry?.isFolded(scrolled: scrolled, wasFolded: isFolded) ?? false
        if isFolded != self.isFolded { self.isFolded = isFolded }
    }
}
