#if os(iOS)
import UIKit

/// The watch page's way out: its stage flies to where the mini player's artwork rests while the rest of the page fades,
/// over the page underneath. Run as the pop of a page whose screen is an `EpisodeMinimizingScreen`, however it leaves:
/// the stage dragged down, the back swipe or its minimize button. Interactive, it follows the drag's
/// `UIPercentDrivenInteractiveTransition`. With Reduce Motion the page only fades.
final class EpisodeMinimizeAnimator: NSObject, UIViewControllerAnimatedTransitioning {
    private static let duration: TimeInterval = 0.35
    /// The share of the flight the rest of the page takes to fade, so the stage lands over the page underneath.
    private static let fadeShare = 0.4
    /// Where in the flight the stage starts fading into the mini player that slides in after it.
    private static let stageFadeStart = 0.8
    private static let artworkCornerRadius: CGFloat = 8

    /// The stage's frame in the window, or nil to fly the whole page.
    private let stageFrame: CGRect?
    /// The mini player's artwork in the window.
    private let targetFrame: CGRect
    private let isReducedMotion: Bool

    init(stageFrame: CGRect?, targetFrame: CGRect, isReducedMotion: Bool) {
        self.stageFrame = stageFrame
        self.targetFrame = targetFrame
        self.isReducedMotion = isReducedMotion
    }

    func transitionDuration(using transitionContext: UIViewControllerContextTransitioning?) -> TimeInterval {
        Self.duration
    }

    func animateTransition(using transitionContext: UIViewControllerContextTransitioning) {
        let container = transitionContext.containerView
        guard let fromView = transitionContext.view(forKey: .from),
              let toView = transitionContext.view(forKey: .to),
              let toController = transitionContext.viewController(forKey: .to)
        else {
            transitionContext.completeTransition(!transitionContext.transitionWasCancelled)
            return
        }
        toView.frame = transitionContext.finalFrame(for: toController)
        container.insertSubview(toView, belowSubview: fromView)
        let flyingView = isReducedMotion ? nil : makeFlyingView(from: fromView, in: container)
        let target = container.convert(targetFrame, from: nil)
        let options: UIView.KeyframeAnimationOptions = transitionContext.isInteractive ? [.calculationModeLinear] : []
        UIView.animateKeyframes(withDuration: Self.duration, delay: 0, options: options) {
            if let flyingView {
                UIView.addKeyframe(withRelativeStartTime: 0, relativeDuration: Self.fadeShare) {
                    fromView.alpha = 0
                }
                UIView.addKeyframe(withRelativeStartTime: 0, relativeDuration: 1) {
                    flyingView.frame = target
                    flyingView.layer.cornerRadius = Self.artworkCornerRadius
                }
                UIView.addKeyframe(withRelativeStartTime: Self.stageFadeStart, relativeDuration: 1 - Self.stageFadeStart) {
                    flyingView.alpha = 0
                }
            } else {
                UIView.addKeyframe(withRelativeStartTime: 0, relativeDuration: 1) {
                    fromView.alpha = 0
                }
            }
        } completion: { _ in
            flyingView?.removeFromSuperview()
            fromView.alpha = 1
            transitionContext.completeTransition(!transitionContext.transitionWasCancelled)
        }
    }

    /// A picture of the stage (or of the page, without one) that flies over the page as it fades.
    private func makeFlyingView(from fromView: UIView, in container: UIView) -> UIView? {
        let frame = stageFrame.map { fromView.convert($0, from: nil) } ?? fromView.bounds
        guard frame.width > 0, frame.height > 0,
              let snapshot = fromView.resizableSnapshotView(
                  from: frame,
                  afterScreenUpdates: false,
                  withCapInsets: .zero
              )
        else { return nil }
        snapshot.frame = container.convert(frame, from: fromView)
        snapshot.clipsToBounds = true
        snapshot.layer.cornerCurve = .continuous
        container.addSubview(snapshot)
        return snapshot
    }
}

/// Opening the watch page: it rises a little as it fades in, the mini player's way back up. With Reduce Motion it only
/// fades.
final class EpisodeExpandAnimator: NSObject, UIViewControllerAnimatedTransitioning {
    private static let duration: TimeInterval = 0.3
    private static let riseShare: CGFloat = 0.25

    private let isReducedMotion: Bool

    init(isReducedMotion: Bool) {
        self.isReducedMotion = isReducedMotion
    }

    func transitionDuration(using transitionContext: UIViewControllerContextTransitioning?) -> TimeInterval {
        Self.duration
    }

    func animateTransition(using transitionContext: UIViewControllerContextTransitioning) {
        guard let toView = transitionContext.view(forKey: .to),
              let toController = transitionContext.viewController(forKey: .to)
        else {
            transitionContext.completeTransition(!transitionContext.transitionWasCancelled)
            return
        }
        let finalFrame = transitionContext.finalFrame(for: toController)
        toView.frame = finalFrame
        transitionContext.containerView.addSubview(toView)
        toView.alpha = 0
        if !isReducedMotion {
            toView.transform = CGAffineTransform(translationX: 0, y: finalFrame.height * Self.riseShare)
        }
        UIView.animate(withDuration: Self.duration, delay: 0, options: [.curveEaseOut]) {
            toView.alpha = 1
            toView.transform = .identity
        } completion: { _ in
            toView.alpha = 1
            toView.transform = .identity
            transitionContext.completeTransition(!transitionContext.transitionWasCancelled)
        }
    }
}

/// Turns the stage's drag (or the edge swipe on the watch page) into the minimize's progress: a fling down or a drag
/// past a third of the way minimizes, anything less springs back.
final class EpisodeMinimizeInteraction: UIPercentDrivenInteractiveTransition {
    private static let completeProgress: CGFloat = 0.35
    private static let flingDistance: CGFloat = 120

    /// How far the drag travels for the whole of the minimize.
    private let travel: CGFloat

    init(travel: CGFloat) {
        self.travel = max(travel, 160)
        super.init()
        completionCurve = .easeOut
    }

    func progress(for translation: CGFloat) -> CGFloat {
        min(max(translation / travel, 0), 1)
    }

    func update(translation: CGFloat) {
        update(progress(for: translation))
    }

    /// `predictedTranslation` is where the drag would end, its speed carried on: far past it is a fling.
    func end(translation: CGFloat, predictedTranslation: CGFloat) {
        let fling = predictedTranslation - translation
        let isFlungDown = fling > Self.flingDistance
        let isFlungUp = fling < -Self.flingDistance
        if isFlungDown || (!isFlungUp && progress(for: translation) > Self.completeProgress) {
            finish()
        } else {
            cancel()
        }
    }
}
#endif
