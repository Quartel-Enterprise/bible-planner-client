import Lottie
import QuartzCore

/// The two copies a cover is made of.
enum CoverCopy {
    case grey
    case colored
}

/// Builds the layers that play a segment, one at a time and off the main thread: each has some 70 layers with their
/// keyframes, which would hold a scroll for several frames. Core Animation moves them by itself afterwards.
///
/// A layer starts to move when it is added to one on screen, so two copies added together show the same frame.
actor CoverPlayers {
    static let shared = CoverPlayers()

    /// A layer only its builder has seen, handed over to the main thread.
    struct Player: @unchecked Sendable {
        let layer: LottieAnimationLayer
    }

    /// Nil when it was cancelled meanwhile. `startFrame` is where a loop that repeats begins.
    func player(
        _ copy: CoverCopy,
        of art: CoverArt,
        segment: CoverSegment,
        startFrame: AnimationFrameTime? = nil,
        scale: CGFloat
    ) -> Player? {
        guard !Task.isCancelled, let animation = copy == .grey ? art.grey() : art.colored else { return nil }
        // This thread has no run loop to commit the layers' changes.
        return CATransaction.withoutActions {
            // Core Animation's engine, never the main thread one `.automatic` may fall back to for some files: that one
            // must be built and moved on the main thread.
            let layer = LottieAnimationLayer(
                animation: animation,
                configuration: LottieConfiguration(renderingEngine: .coreAnimation)
            )
            layer.screenScale = scale
            layer.anchorPoint = .zero
            layer.animationLayer?.position = CGPoint(x: animation.size.width / 2, y: animation.size.height / 2)
            layer.currentFrame = startFrame ?? animation.frame(of: segment)
            layer.play(marker: segment.rawValue, loopMode: segment == .finale ? .playOnce : .loop)
            // Sets the keyframes now instead of on the main thread, once it is on screen.
            layer.animationLayer?.displayIfNeeded()
            return Player(layer: layer)
        }
    }
}
