import CoreGraphics

/// Whether the reader's bars are out of the way: an iPhone reading upright hides them as the reader scrolls down into
/// the text and brings them back as it scrolls up, as Safari and Books do, so the text gets the whole screen.
struct ReaderBarsOnScroll: Equatable {
    /// Where the text is scrolled to, as the scroll view reports it.
    struct Metrics: Equatable {
        /// The scroll view's content offset.
        var offset: CGFloat
        var topInset: CGFloat
        /// The furthest the text scrolls down without bouncing.
        var maxOffset: CGFloat
        /// Whether the end of the text is where the bar's read button is wanted.
        var endsInBar: Bool
    }

    /// How far the reader scrolls one way before the bars follow, so a finger's wobble doesn't flick them.
    private static let travelThreshold: CGFloat = 24
    /// Near the top of the text the bars always show: the chapter's header sits under them.
    private static let topSlack: CGFloat = 8
    /// How near the end of the text brings the bars back: where a paged chapter is marked read.
    private static let endReach: CGFloat = 48
    /// Text left to scroll that still hides the bars. Farther than `endReach`, so that going back and forth close to
    /// the end doesn't flick them.
    private static let endKeep: CGFloat = 144

    private(set) var isHidden = false
    private var travel: CGFloat = 0

    /// The text scrolled from `old` to `new`; `isUserScrolling` is whether the reader's own finger moved it.
    mutating func onScroll(from old: Metrics, to new: Metrics, isUserScrolling: Bool) {
        let delta = new.offset - old.offset
        // Why: a new inset or a chapter's new height is no scroll.
        guard delta != 0 else { return }
        // Why: arriving at the top shows the bars however it got there, a tap on the status bar included.
        if delta < 0, new.offset + new.topInset <= Self.topSlack {
            show()
            return
        }
        let remaining = new.maxOffset - new.offset
        // Why: arriving at the end shows the bars however it got there, as at the top.
        if new.endsInBar, delta > 0, remaining <= Self.endReach {
            show()
            return
        }
        // Why: the mini player leaving shortens the text, and the bounce at its end springs back; neither is the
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
            isHidden = isHidden || !new.endsInBar || remaining > Self.endKeep
        } else if travel < -Self.travelThreshold {
            isHidden = false
        }
    }

    mutating func show() {
        isHidden = false
        travel = 0
    }
}
