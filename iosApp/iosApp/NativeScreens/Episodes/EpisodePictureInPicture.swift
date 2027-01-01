#if os(iOS)
import AVKit
import Shared
import SwiftUI

/// The watch page's video in the system's Picture-in-Picture window, as YouTube's: leaving the app while a video plays
/// starts it by itself, and the window shows the stage's scenes alone, with the system's play/pause and ±10 s, which
/// drive the episode through the page's ViewModel. The stage is drawn by SwiftUI rather than played by an AVPlayer, so
/// its scenes are drawn here into frames for a sample buffer layer, which the system's window shows. Audio only, a
/// paused or loading episode, and a device without Picture-in-Picture leave the app as before, the audio going on.
@MainActor
@Observable
final class EpisodePictureInPicture: NSObject {
    private static let frameSize = CGSize(width: 640, height: 360)

    /// Whether the system's window shows the video, so the page keeps its frames coming while the app is away.
    private(set) var isActive = false

    @ObservationIgnored let displayLayer = AVSampleBufferDisplayLayer()
    @ObservationIgnored private var controller: AVPictureInPictureController?
    @ObservationIgnored private var onEvent: (any EpisodePlayerUiEvent) -> Void = { _ in }
    @ObservationIgnored private var scenes: [ActiveSceneModel] = []
    @ObservationIgnored private var isPlaying = false
    @ObservationIgnored private var durationSeconds: Double = 0
    @ObservationIgnored private var isRestoring = false
    @ObservationIgnored private var lastFrameKey: String?
    /// Reused buffers, as the window draws ten frames a second while it shows.
    @ObservationIgnored private var bufferPool: CVPixelBufferPool?
    /// Scene pictures being fetched for the window, which the stage may not have loaded with the app away.
    @ObservationIgnored private var loadingImageKeys: Set<String> = []

    override init() {
        super.init()
        displayLayer.videoGravity = .resizeAspectFill
        var timebase: CMTimebase?
        CMTimebaseCreateWithSourceClock(
            allocator: kCFAllocatorDefault,
            sourceClock: CMClockGetHostTimeClock(),
            timebaseOut: &timebase
        )
        displayLayer.controlTimebase = timebase
    }

    /// Called once the layer is in the window, as the system only starts a window from a layer on screen.
    func attach() {
        guard controller == nil, AVPictureInPictureController.isPictureInPictureSupported() else { return }
        let source = AVPictureInPictureController.ContentSource(
            sampleBufferDisplayLayer: displayLayer,
            playbackDelegate: self
        )
        let controller = AVPictureInPictureController(contentSource: source)
        controller.delegate = self
        controller.requiresLinearPlayback = false
        self.controller = controller
    }

    /// Follows the page's state, ten times a second while an episode plays.
    func update(state: EpisodePlayerUiStateLoaded?, onEvent: @escaping (any EpisodePlayerUiEvent) -> Void) {
        self.onEvent = onEvent
        let isPlaying = state?.statusKind == .playing
        let isEligible = isPlaying && state?.isAudioOnly == false
        controller?.canStartPictureInPictureAutomaticallyFromInline = isEligible
        scenes = state?.frame?.scenes ?? []
        let durationSeconds = state?.durationSeconds ?? 0
        // Another episode playing in place has its own length, which the window's progress asks for again.
        if self.durationSeconds != durationSeconds {
            self.durationSeconds = durationSeconds
            controller?.invalidatePlaybackState()
        }
        let positionSeconds = state?.positionSeconds ?? 0
        if let timebase = displayLayer.controlTimebase {
            CMTimebaseSetTime(timebase, time: CMTime(seconds: positionSeconds, preferredTimescale: 600))
            CMTimebaseSetRate(timebase, rate: isPlaying ? Double(state?.speed ?? 1) : 0)
        }
        if self.isPlaying != isPlaying {
            self.isPlaying = isPlaying
            controller?.invalidatePlaybackState()
        }
        enqueueFrame()
    }

    /// The scenes on now, each zoomed or panned as the stage draws it, the later ones over the earlier. Until the window
    /// shows, only a change of scene draws a frame, ready for its start, rather than ten a second behind the page.
    private func enqueueFrame() {
        let frameKey = scenes.map { scene in
            let isLoaded = EpisodeSceneImages.shared.cachedImage(forKey: scene.scene.imageCacheKey) != nil
            return isActive ? "\(scene.scene.imageCacheKey)@\(scene.progress)" : "\(scene.scene.imageCacheKey)@\(isLoaded)"
        }.joined(separator: "|")
        guard frameKey != lastFrameKey, let pixelBuffer = drawFrame() else { return }
        lastFrameKey = frameKey
        if displayLayer.status == .failed { displayLayer.flush() }
        if let sampleBuffer = Self.sampleBuffer(from: pixelBuffer) {
            displayLayer.enqueue(sampleBuffer)
        }
    }

    private func drawFrame() -> CVPixelBuffer? {
        let size = Self.frameSize
        var buffer: CVPixelBuffer?
        if let pool = pixelBufferPool(size: size) {
            CVPixelBufferPoolCreatePixelBuffer(kCFAllocatorDefault, pool, &buffer)
        }
        guard let buffer else { return nil }
        CVPixelBufferLockBaseAddress(buffer, [])
        defer { CVPixelBufferUnlockBaseAddress(buffer, []) }
        guard let context = CGContext(
            data: CVPixelBufferGetBaseAddress(buffer),
            width: Int(size.width),
            height: Int(size.height),
            bitsPerComponent: 8,
            bytesPerRow: CVPixelBufferGetBytesPerRow(buffer),
            space: CGColorSpaceCreateDeviceRGB(),
            bitmapInfo: CGImageAlphaInfo.premultipliedFirst.rawValue | CGBitmapInfo.byteOrder32Little.rawValue
        ) else { return nil }
        context.setFillColor(UIColor(EpisodeStageColors.background).cgColor)
        context.fill(CGRect(origin: .zero, size: size))
        for scene in scenes {
            guard let image = EpisodeSceneImages.shared.cachedImage(forKey: scene.scene.imageCacheKey)?.cgImage else {
                loadMissingImage(scene)
                continue
            }
            let motion = SceneMotionKind(scene.scene.motion)
            let zoom = StageSceneImage.zoom(motion: motion, progress: scene.progress)
            let shift = motion == .pan ? StageSceneImage.panShift * (2 * scene.progress - 1) : 0
            let fill = max(size.width / CGFloat(image.width), size.height / CGFloat(image.height)) * zoom
            let drawn = CGSize(width: CGFloat(image.width) * fill, height: CGFloat(image.height) * fill)
            context.draw(
                image,
                in: CGRect(
                    x: (size.width - drawn.width) / 2 + size.width * shift,
                    y: (size.height - drawn.height) / 2,
                    width: drawn.width,
                    height: drawn.height
                )
            )
        }
        return buffer
    }

    private func pixelBufferPool(size: CGSize) -> CVPixelBufferPool? {
        if let bufferPool { return bufferPool }
        let attributes: [CFString: Any] = [
            kCVPixelBufferPixelFormatTypeKey: kCVPixelFormatType_32BGRA,
            kCVPixelBufferWidthKey: Int(size.width),
            kCVPixelBufferHeightKey: Int(size.height),
            kCVPixelBufferCGImageCompatibilityKey: true,
            kCVPixelBufferCGBitmapContextCompatibilityKey: true,
            kCVPixelBufferIOSurfacePropertiesKey: [:] as CFDictionary,
        ]
        var pool: CVPixelBufferPool?
        CVPixelBufferPoolCreate(kCFAllocatorDefault, nil, attributes as CFDictionary, &pool)
        bufferPool = pool
        return pool
    }

    /// Fetches a scene's picture the cache lacks, and draws the frame again once it arrives.
    private func loadMissingImage(_ scene: ActiveSceneModel) {
        let key = scene.scene.imageCacheKey
        guard !loadingImageKeys.contains(key) else { return }
        loadingImageKeys.insert(key)
        let url = scene.scene.imageUrl
        Task { [weak self] in
            _ = await EpisodeSceneImages.shared.image(for: url, key: key)
            self?.loadingImageKeys.remove(key)
            self?.lastFrameKey = nil
            self?.enqueueFrame()
        }
    }

    private static func sampleBuffer(from pixelBuffer: CVPixelBuffer) -> CMSampleBuffer? {
        var format: CMVideoFormatDescription?
        CMVideoFormatDescriptionCreateForImageBuffer(
            allocator: kCFAllocatorDefault,
            imageBuffer: pixelBuffer,
            formatDescriptionOut: &format
        )
        guard let format else { return nil }
        var timing = CMSampleTimingInfo(duration: .invalid, presentationTimeStamp: .zero, decodeTimeStamp: .invalid)
        var sampleBuffer: CMSampleBuffer?
        CMSampleBufferCreateReadyWithImageBuffer(
            allocator: kCFAllocatorDefault,
            imageBuffer: pixelBuffer,
            formatDescription: format,
            sampleTiming: &timing,
            sampleBufferOut: &sampleBuffer
        )
        guard let sampleBuffer else { return nil }
        // Shown as soon as it arrives: each frame is the stage at that moment, not a video with its own clock.
        if let attachments = CMSampleBufferGetSampleAttachmentsArray(sampleBuffer, createIfNecessary: true),
           CFArrayGetCount(attachments) > 0 {
            let dictionary = unsafeBitCast(CFArrayGetValueAtIndex(attachments, 0), to: CFMutableDictionary.self)
            CFDictionarySetValue(
                dictionary,
                Unmanaged.passUnretained(kCMSampleAttachmentKey_DisplayImmediately).toOpaque(),
                Unmanaged.passUnretained(kCFBooleanTrue).toOpaque()
            )
        }
        return sampleBuffer
    }

    private func send(_ control: EpisodePictureInPictureControl) {
        onEvent(EpisodePlayerUiEventOnPictureInPictureControlClick(control: control))
    }
}

extension EpisodePictureInPicture: @preconcurrency AVPictureInPictureSampleBufferPlaybackDelegate {
    func pictureInPictureController(_ controller: AVPictureInPictureController, setPlaying playing: Bool) {
        guard playing != isPlaying else { return }
        send(.playPause)
    }

    func pictureInPictureControllerTimeRangeForPlayback(_ controller: AVPictureInPictureController) -> CMTimeRange {
        CMTimeRange(start: .zero, duration: CMTime(seconds: durationSeconds, preferredTimescale: 600))
    }

    func pictureInPictureControllerIsPlaybackPaused(_ controller: AVPictureInPictureController) -> Bool {
        !isPlaying
    }

    func pictureInPictureController(
        _ controller: AVPictureInPictureController,
        didTransitionToRenderSize newRenderSize: CMVideoDimensions
    ) {}

    func pictureInPictureController(
        _ controller: AVPictureInPictureController,
        skipByInterval skipInterval: CMTime,
        completion completionHandler: @escaping () -> Void
    ) {
        send(skipInterval.seconds < 0 ? .skipBackward : .skipForward)
        completionHandler()
    }
}

extension EpisodePictureInPicture: @preconcurrency AVPictureInPictureControllerDelegate {
    func pictureInPictureControllerWillStartPictureInPicture(_ controller: AVPictureInPictureController) {
        isRestoring = false
    }

    /// Only once the window shows: one that fails to start ends there, without having kept the page visible.
    func pictureInPictureControllerDidStartPictureInPicture(_ controller: AVPictureInPictureController) {
        isActive = true
        onEvent(EpisodePlayerUiEventOnPictureInPictureChange(isActive: true, isDismissed: false))
    }

    func pictureInPictureController(
        _ controller: AVPictureInPictureController,
        failedToStartPictureInPictureWithError error: any Error
    ) {
        isActive = false
    }

    /// Back to the app (the window's expand button) restores first; a window closed with its own button, with the app
    /// still away, doesn't, and pauses the episode as a closed video stops.
    func pictureInPictureControllerDidStopPictureInPicture(_ controller: AVPictureInPictureController) {
        isActive = false
        // Back in the app (through its icon too) is no close, whether or not the system asked to restore first.
        let isAppActive = UIApplication.shared.applicationState == .active
        onEvent(EpisodePlayerUiEventOnPictureInPictureChange(isActive: false, isDismissed: !isRestoring && !isAppActive))
        isRestoring = false
    }

    func pictureInPictureController(
        _ controller: AVPictureInPictureController,
        restoreUserInterfaceForPictureInPictureStopWithCompletionHandler completionHandler: @escaping (Bool) -> Void
    ) {
        isRestoring = true
        completionHandler(true)
    }
}

/// The layer the system's window takes its video from, behind the watch page, where it is on screen as the system
/// asks, under the page that covers it. It lies under the stage, which the system's window grows from and goes back to.
struct EpisodePictureInPictureLayer: UIViewRepresentable {
    let pictureInPicture: EpisodePictureInPicture
    let model: EpisodePlayerScreenModel

    func makeUIView(context: Context) -> LayerHostView {
        let view = LayerHostView()
        view.isUserInteractionEnabled = false
        view.hostedLayer = pictureInPicture.displayLayer
        view.layer.addSublayer(pictureInPicture.displayLayer)
        view.onWindow = { [weak pictureInPicture] in pictureInPicture?.attach() }
        view.stageFrame = model.stageFrame
        model.onStageFrameChange = { [weak view] in view?.stageFrame = $0 }
        return view
    }

    func updateUIView(_ uiView: LayerHostView, context: Context) {}

    final class LayerHostView: UIView {
        var hostedLayer: CALayer?
        var onWindow: () -> Void = {}
        var stageFrame: CGRect? {
            didSet { setNeedsLayout() }
        }

        override func layoutSubviews() {
            super.layoutSubviews()
            // Why: the system only starts a window from a layer on screen, so with no stage there (full screen, or one
            // scrolled away) the layer takes the whole page. A stage's middle has to be clear of the bars, as one
            // scrolled behind them still lies within the page's bounds.
            let visible = bounds.inset(by: safeAreaInsets)
            let stage = stageFrame.map { convert($0, from: nil) }.flatMap {
                !$0.isEmpty && visible.contains(CGPoint(x: $0.midX, y: $0.midY)) ? $0 : nil
            }
            CATransaction.begin()
            CATransaction.setDisableActions(true)
            hostedLayer?.frame = stage ?? bounds
            CATransaction.commit()
        }

        override func didMoveToWindow() {
            super.didMoveToWindow()
            if window != nil { onWindow() }
        }
    }
}
#endif
