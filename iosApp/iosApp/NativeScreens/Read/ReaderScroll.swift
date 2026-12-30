import Observation
import SwiftUI

/// Where the reader's text is scrolled to. The text reports it on every frame of a scroll, so the reader's body reads
/// only what changes what it draws: where the top of the text stands among the chapters (`place`). Whether the bars are
/// away, and how far what floats over them drops, is for the small views that move with the bars.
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
    /// The bottom bar's height, zero without one.
    var bottomBarHeight: CGFloat = 0
    @ObservationIgnored private var bars = ReaderBarsOnScroll()
    /// What dropped stays clear of the screen's bottom edge.
    private static let dropMargin: CGFloat = 8

    func onScroll(from old: ReaderBarsOnScroll.Metrics, to new: ReaderBarsOnScroll.Metrics, isUserScrolling: Bool) {
        bars.onScroll(from: old, to: new, isUserScrolling: isUserScrolling)
        updateBars()
    }

    /// How far down what floats over the bottom bar goes while the bars are away. The bar's room stays reserved, since an
    /// inset that changes under a scrolling finger moves the text.
    var bottomDrop: CGFloat {
        areBarsHidden ? max(bottomBarHeight - Self.dropMargin, 0) : 0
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

/// Takes what floats over the bottom bar down into its place while the bars are away. In a modifier of its own, as
/// `ReaderScrollPosition`, so the bars coming and going never draw the reader again.
struct ReaderBarsDrop: ViewModifier {
    let scroll: ReaderScroll

    func body(content: Content) -> some View {
        content
            .offset(y: scroll.bottomDrop)
            .animation(.snappy, value: scroll.bottomDrop)
    }
}

/// Leaves hiding the navigation bar to the reader alone. On an iPhone Duo iOS 27 also minimizes it by itself as the text
/// scrolls down, and only a scroll back up undoes that: showing the bar doesn't, so a Duo unfolded with the bars away kept
/// the items at the top out of sight.
struct ReaderBarsWithoutSystemMinimization: ViewModifier {
    func body(content: Content) -> some View {
        #if os(iOS)
        if #available(iOS 27.0, *) {
            content.toolbarMinimizationBehavior(.never, for: .navigationBar)
        } else {
            content
        }
        #else
        content
        #endif
    }
}

/// Tells the page when the bars come and go. With the navigation bar away the status bar keeps a backing, so the time
/// doesn't sit on the text.
struct ReaderBarsFollower: View {
    let model: ReadScreenModel
    let scroll: ReaderScroll

    var body: some View {
        GeometryReader { proxy in
            Rectangle()
                .fill(.bar)
                // What is left is the status bar's, which a call or a rotation can change meanwhile.
                .frame(height: max(proxy.safeAreaInsets.top - model.hiddenBarRoom, 0))
                .offset(y: -proxy.safeAreaInsets.top)
                .opacity(scroll.areBarsHidden ? 1 : 0)
                .animation(.snappy, value: scroll.areBarsHidden)
        }
        .allowsHitTesting(false)
        .accessibilityHidden(true)
        .onChange(of: scroll.areBarsHidden) { _, isHidden in
            model.setBarsHidden(isHidden)
        }
    }
}
