import CoreGraphics

/// Whether the reader's bars are out of the way: an iPhone reading upright hides them as the reader scrolls down into
/// the text and brings them back as it scrolls up, as Safari and Books do, so the text gets the whole screen.
struct ReaderBarsOnScroll: Equatable {
    /// Where the text is scrolled to, as the scroll view reports it.
    struct Metrics: Equatable {
        /// The scroll view's content offset, which hiding the navigation bar leaves in place while the inset changes.
        var offset: CGFloat
        var topInset: CGFloat
        /// The furthest the text scrolls down without bouncing.
        var maxOffset: CGFloat
    }

    /// How far the reader scrolls one way before the bars follow, so a finger's wobble doesn't flick them.
    private static let travelThreshold: CGFloat = 24
    /// Near the top of the text the bars always show: the chapter's header sits under them.
    private static let topSlack: CGFloat = 8

    private(set) var isHidden = false
    private var travel: CGFloat = 0

    /// The text scrolled from `old` to `new`; `isUserScrolling` is whether the reader's own finger moved it.
    mutating func onScroll(from old: Metrics, to new: Metrics, isUserScrolling: Bool) {
        let delta = new.offset - old.offset
        // Why: the bars coming or going change the insets alone, which is no scroll.
        guard delta != 0 else { return }
        // Why: arriving at the top shows the bars however it got there, a tap on the status bar included.
        if delta < 0, new.offset + new.topInset <= Self.topSlack {
            show()
            return
        }
        // Why: the bottom bar leaving shortens the text, and the bounce at its end springs back; neither is the
        // reader turning around.
        let isClamping = new.maxOffset < old.maxOffset
        let isBouncing = old.offset > old.maxOffset || new.offset > new.maxOffset
        guard isUserScrolling, !isClamping, !isBouncing else { return }
        // Why: a turn of direction starts counting again, so the bars answer the latest way the reader went.
        if (delta > 0) != (travel > 0) {
            travel = 0
        }
        travel += delta
        if travel > Self.travelThreshold {
            isHidden = true
        } else if travel < -Self.travelThreshold {
            isHidden = false
        }
    }

    mutating func show() {
        isHidden = false
        travel = 0
    }
}
