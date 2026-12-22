#if os(iOS)
import UIKit

/// A stroke of an Apple Pencil: it begins once the Pencil moves, so a tap and a hold of it stay with whatever is under
/// it, and it holds the scroll still until it ends, whatever a hand resting on the screen does.
final class PencilStrokeRecognizer: UIGestureRecognizer {
    /// How far the Pencil moves before it is a stroke.
    var movementToBegin: CGFloat = 0
    var onTouchDown: () -> Void = {}
    var onTouchUp: () -> Void = {}

    private var pencil: UITouch?
    private var downLocation: CGPoint = .zero
    /// Kept apart from `state`, which stays possible for as long as the swipe back has not given up on the touch.
    private var hasMoved = false
    private weak var heldPan: UIPanGestureRecognizer?

    init() {
        super.init(target: nil, action: nil)
        allowedTouchTypes = [NSNumber(value: UITouch.TouchType.pencil.rawValue)]
    }

    override func touchesBegan(_ touches: Set<UITouch>, with event: UIEvent) {
        for touch in touches {
            guard pencil == nil else {
                ignore(touch, for: event)
                continue
            }
            pencil = touch
            downLocation = touch.location(in: nil)
            onTouchDown()
        }
    }

    override func touchesMoved(_ touches: Set<UITouch>, with _: UIEvent) {
        guard let pencil, touches.contains(pencil) else { return }
        guard !hasMoved else {
            state = .changed
            return
        }
        guard pencil.location(in: nil).distance(to: downLocation) > movementToBegin else { return }
        hasMoved = true
        holdScroll()
        state = .began
    }

    override func touchesEnded(_ touches: Set<UITouch>, with _: UIEvent) {
        guard let pencil, touches.contains(pencil) else { return }
        state = hasMoved ? .ended : .failed
        release()
    }

    override func touchesCancelled(_ touches: Set<UITouch>, with _: UIEvent) {
        guard let pencil, touches.contains(pencil) else { return }
        state = hasMoved ? .cancelled : .failed
        release()
    }

    /// Also how a touch ends that another recognizer took or whose view went away.
    override func reset() {
        super.reset()
        hasMoved = false
        release()
    }

    private func release() {
        heldPan?.isEnabled = true
        heldPan = nil
        if pencil != nil {
            pencil = nil
            onTouchUp()
        }
    }

    private func holdScroll() {
        guard let pan = (pencil?.view ?? view)?.enclosingScrollView?.panGestureRecognizer, pan.isEnabled else { return }
        pan.isEnabled = false
        heldPan = pan
    }
}

extension UIView {
    /// The scroll view this view is in, or is.
    var enclosingScrollView: UIScrollView? {
        var view: UIView? = self
        while let current = view {
            if let scroll = current as? UIScrollView { return scroll }
            view = current.superview
        }
        return nil
    }
}
#endif
