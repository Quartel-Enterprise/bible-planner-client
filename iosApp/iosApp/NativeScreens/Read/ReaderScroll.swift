import Observation
import SwiftUI

/// Where the reader's text is scrolled to. The text reports it on every frame of a scroll, so the reader's body reads
/// only what changes what it draws: where the top of the text stands among the chapters, and whether the bars are away.
@Observable
final class ReaderScroll {
    /// The part of the text at the top of the screen, which changes from one chapter to the next and not at each verse.
    enum Place: Equatable {
        case loadingPrevious
        case loadingNext
        case header(ReadChapterKey)
        /// Anywhere in a chapter below its header.
        case text(ReadChapterKey)

        init(_ item: ReadItemID) {
            switch item {
            case .loadingPrevious: self = .loadingPrevious
            case .loadingNext: self = .loadingNext
            case let .header(chapter): self = .header(chapter)
            case let .verse(chapter, _), let .study(chapter), let .end(chapter): self = .text(chapter)
            }
        }
    }

    /// The topmost row, a new one at each verse that passes. Only `scrollPosition` reads it: a view that read it here
    /// would be drawn again at each verse.
    var topItem: ReadItemID? {
        didSet {
            let newPlace = topItem.map(Place.init)
            if newPlace != place {
                place = newPlace
            }
        }
    }

    private(set) var place: Place?
    private(set) var areBarsHidden = false
    @ObservationIgnored private var bars = ReaderBarsOnScroll()

    func onScroll(from old: ReaderBarsOnScroll.Metrics, to new: ReaderBarsOnScroll.Metrics, isUserScrolling: Bool) {
        bars.onScroll(from: old, to: new, isUserScrolling: isUserScrolling)
        updateBars()
    }

    func showBars() {
        bars.show()
        updateBars()
    }

    private func updateBars() {
        if areBarsHidden != bars.isHidden {
            areBarsHidden = bars.isHidden
        }
    }
}

/// Keeps `ReaderScroll.topItem` and the list in step, in a modifier of its own so that a verse passing updates only it.
struct ReaderScrollPosition: ViewModifier {
    @Bindable var scroll: ReaderScroll

    func body(content: Content) -> some View {
        // Why: the read that makes a position set by the reader (a verse to focus) redraw this modifier, whether or not
        // `scrollPosition` reads the binding itself.
        let _ = scroll.topItem
        // By its leading edge, which every row has where the reader's is. By the middle, a reader that hasn't been
        // scrolled yet drew the text to one side once an iPad turned and the margin came up beside it.
        content.scrollPosition(id: $scroll.topItem, anchor: .topLeading)
    }
}
