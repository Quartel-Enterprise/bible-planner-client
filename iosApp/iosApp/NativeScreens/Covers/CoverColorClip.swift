import QuartzCore

/// Cuts a cover's colored copy from the bottom at the share of the book read, and moves that cut.
///
/// A movement goes from one share to another, not from one height to another: a cover that changes its size in the middle
/// (the wide one, unfolding at the top of its page) goes on in the new size from where it was.
final class CoverColorClip: CALayer {
    private struct Rise {
        let from: Double
        let start: CFTimeInterval
        let duration: CFTimeInterval
    }

    /// Where the color is, or is going to; nil until a cover says it.
    private(set) var share: Double?
    private var size = CGSize.zero
    private var rise: Rise?

    /// When the color gets to its share, in the past once it did.
    var riseEnd: CFTimeInterval {
        rise.map { $0.start + $0.duration } ?? 0
    }

    override init() {
        super.init()
        masksToBounds = true
        // Only the bounds grow with the share, so what is inside stays in place.
        anchorPoint = CGPoint(x: 0.5, y: 1)
    }

    /// Core Animation's own copies, which it draws from.
    override init(layer: Any) {
        if let clip = layer as? CoverColorClip {
            share = clip.share
            size = clip.size
            rise = clip.rise
        }
        super.init(layer: layer)
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not supported")
    }

    /// Fills `size`, the cover's.
    func layout(in size: CGSize) {
        // A layout that keeps the size has nothing to place again, and a rise doesn't start over.
        guard size != self.size else { return }
        self.size = size
        place()
    }

    /// Goes to `share` at once. Nil for a cover that says it later.
    func set(share: Double?) {
        self.share = share
        rise = nil
        place()
    }

    /// Goes to `share` in `duration`, from where the color shows now.
    func move(to share: Double, duration: CFTimeInterval) {
        rise = Rise(from: shownShare, start: CACurrentMediaTime(), duration: duration)
        self.share = share
        place()
    }

    /// The share on screen, in the middle of a movement too.
    var shownShare: Double {
        guard let rise, riseEnd > CACurrentMediaTime() else { return share ?? 0 }
        // Not drawn since the movement began.
        guard let shown = presentation()?.bounds, shown.maxY > 0 else { return rise.from }
        return shown.height / shown.maxY
    }

    private func bounds(at share: Double) -> CGRect {
        let height = size.height * share
        return CGRect(x: 0, y: size.height - height, width: size.width, height: height)
    }

    private func place() {
        CATransaction.withoutActions {
            position = CGPoint(x: size.width / 2, y: size.height)
            bounds = bounds(at: share ?? 0)
            guard let rise, riseEnd > CACurrentMediaTime() else {
                removeAnimation(forKey: Self.riseKey)
                return
            }
            let animation = CABasicAnimation(keyPath: "bounds")
            animation.fromValue = bounds(at: rise.from)
            animation.toValue = bounds
            // The same start in every size, so the movement keeps its pace.
            animation.beginTime = convertTime(rise.start, from: nil)
            animation.duration = rise.duration
            animation.timingFunction = CAMediaTimingFunction(name: .easeInEaseOut)
            // Not the share it goes to, for the frame before it begins.
            animation.fillMode = .backwards
            add(animation, forKey: Self.riseKey)
        }
    }

    private static let riseKey = "share"
}
