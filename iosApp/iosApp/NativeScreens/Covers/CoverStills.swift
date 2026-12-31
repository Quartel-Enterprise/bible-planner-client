import Accelerate
import Lottie
import QuartzCore

/// The first frame of a segment, drawn once: what a cover shows until it plays, and where nothing moves.
final class CoverStill {
    let colored: CGImage
    let grey: CGImage?
    /// The files it was drawn from (`CoverArt.fingerprint`).
    let fingerprint: Int

    init(colored: CGImage, grey: CGImage?, fingerprint: Int) {
        self.colored = colored
        self.fingerprint = fingerprint
        self.grey = grey
    }

    fileprivate var byteCount: Int {
        [colored, grey].compactMap { $0 }.reduce(0) { $0 + $1.bytesPerRow * $1.height }
    }
}

/// Draws the stills off the main thread, one at a time, and keeps the last ones, so scrolling back shows them at once.
final class CoverStills: Sendable {
    static let shared = CoverStills()

    struct Request: Hashable {
        let cover: CoverKey
        let segment: CoverSegment
        /// The width of the whole picture, in pixels.
        let pixelWidth: Int

        fileprivate var cacheKey: NSString {
            "\(cover.name)/\(segment.rawValue)/\(pixelWidth)" as NSString
        }
    }

    private let queue = DispatchQueue(label: "covers.stills", qos: .userInitiated)
    /// NSCache is safe from any thread, so the main one reads it without waiting for a drawing.
    private nonisolated(unsafe) let kept: NSCache<NSString, CoverStill> = {
        let cache = NSCache<NSString, CoverStill>()
        cache.totalCostLimit = 48 * 1024 * 1024
        return cache
    }()

    /// Without `art` it isn't known whether the files changed since; with it, a still of older ones is left out.
    func keptStill(_ request: Request, of art: CoverArt?) -> CoverStill? {
        guard let still = kept.object(forKey: request.cacheKey) else { return nil }
        return art == nil || art?.fingerprint == still.fingerprint ? still : nil
    }

    /// `onDrawn` gets the still on the main thread. Cancelling the work a cover left behind skips it while it waits.
    func draw(
        _ request: Request,
        of art: CoverArt,
        onDrawn: @escaping @MainActor (CoverStill) -> Void
    ) -> DispatchWorkItem {
        let work = DispatchWorkItem { [self] in
            guard let still = keptStill(request, of: art) ?? draw(request, of: art) else { return }
            DispatchQueue.main.async { onDrawn(still) }
        }
        queue.async(execute: work)
        return work
    }

    private func draw(_ request: Request, of art: CoverArt) -> CoverStill? {
        guard let context = Self.draw(art.colored, segment: request.segment, pixelWidth: request.pixelWidth),
              let colored = context.makeImage()
        else { return nil }
        let still = CoverStill(colored: colored, grey: art.hasGrey ? Self.grey(context) : nil, fingerprint: art.fingerprint)
        kept.setObject(still, forKey: request.cacheKey, cost: still.byteCount)
        return still
    }

    private static func draw(_ animation: LottieAnimation, segment: CoverSegment, pixelWidth: Int) -> CGContext? {
        let scale = CGFloat(pixelWidth) / animation.size.width
        let pixelHeight = Int((animation.size.height * scale).rounded())
        guard let context = CGContext(
            data: nil,
            width: pixelWidth,
            height: pixelHeight,
            bitsPerComponent: 8,
            bytesPerRow: 0,
            space: CGColorSpace(name: CGColorSpace.sRGB)!,
            bitmapInfo: CGImageAlphaInfo.premultipliedFirst.rawValue | CGBitmapInfo.byteOrder32Little.rawValue
        ) else { return nil }
        // Only this engine puts a frame in the layers' own values, which is what `render(in:)` draws.
        let layer = onThisThread {
            LottieAnimationLayer(
                animation: animation,
                configuration: LottieConfiguration(renderingEngine: .mainThread)
            )
        }
        waitForMainThreadUpdate()
        let frame = animation.frame(of: segment)
        if layer.currentFrame != frame {
            onThisThread { layer.currentFrame = frame }
            waitForMainThreadUpdate()
        }
        guard let frameLayer = layer.animationLayer else { return nil }
        onThisThread {
            // Core Graphics draws from the bottom up, and the file from the top down.
            context.translateBy(x: 0, y: CGFloat(pixelHeight))
            context.scaleBy(x: scale, y: -scale)
            frameLayer.render(in: context)
        }
        return context
    }

    /// The picture as the grey file draws it, without reading that file: the luminance of a blend of colors is the
    /// blend of their luminances, so turning the pixels grey is the same as turning the fills grey.
    private static func grey(_ context: CGContext) -> CGImage? {
        guard let data = context.data else { return nil }
        var pixels = vImage_Buffer(
            data: data,
            height: vImagePixelCount(context.height),
            width: vImagePixelCount(context.width),
            rowBytes: context.bytesPerRow
        )
        let divisor: Int32 = 10000
        // In memory a pixel is blue, green, red and alpha; each row says where one of them goes.
        let toLuminance: [Int16] = [
            722, 722, 722, 0,
            7152, 7152, 7152, 0,
            2126, 2126, 2126, 0,
            0, 0, 0, 10000,
        ]
        vImageMatrixMultiply_ARGB8888(&pixels, &pixels, toLuminance, divisor, nil, nil, vImage_Flags(kvImageNoFlags))
        return context.makeImage()
    }

    /// Lottie asks the main thread to update the layer after each change of frame. The drawing waits for that, so two
    /// threads never touch the same layer: it crashes.
    private static func waitForMainThreadUpdate() {
        DispatchQueue.main.sync {}
    }

    /// Commits the layers' changes, which a thread without a run loop doesn't.
    private static func onThisThread<Result>(_ changes: () -> Result) -> Result {
        CATransaction.begin()
        CATransaction.setDisableActions(true)
        defer { CATransaction.commit() }
        return changes()
    }
}

extension LottieAnimation {
    /// The first frame of `segment`. A series' cover only has the loop, so any other falls back to its start.
    func frame(of segment: CoverSegment) -> AnimationFrameTime {
        frameTime(forMarker: segment.rawValue) ?? startFrame
    }
}
