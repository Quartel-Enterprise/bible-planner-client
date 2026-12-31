import Lottie
import QuartzCore
import Shared
#if os(iOS)
import UIKit
#else
import AppKit
#endif

/// Draws a cover: the grey copy and, over it, the colored one cut from the bottom at the share of the book read.
///
/// It fills its bounds anchored to the bottom, where the files keep the scene. A still stands for the cover until it is
/// on screen and moves, except for a series' (see `CoverView`); only then the players are built, and they go as soon as it leaves the screen.
final class CoverCanvas: PlatformView {
    struct Content: Equatable {
        let cover: CoverKey
        /// The chapters read, from 0 to 1; where the color rises from when the cover opens on its finale. A series' cover, which has no grey copy, is always in full color.
        let share: Double
        let playback: CoverPlayback
        /// False while the app's animations are off or the system asks for less motion.
        let isMoving: Bool
        let isShown: Bool
        /// Whether it holds the frame it is at.
        let isPaused: Bool
    }

    /// The scroll the cover is in, which it never slows down by starting to play.
    var scroll: CoverScroll? {
        didSet {
            #if os(macOS)
            // Set after the cover went into its window, it still hands its scroll view over.
            if scroll !== oldValue, let scrollView = enclosingScrollView, window != nil { scroll?.follow(scrollView) }
            #endif
        }
    }
    /// The finale ended, or its last picture is drawn where nothing moves. Never before there is a cover to see.
    var onFinaleEnd: (() -> Void)?
    /// Whether the files last read are no drawing, which no finale comes from.
    var onUnreadableChange: ((Bool) -> Void)?

    private var content: Content?
    private var artWatch: CoverArtWatch?
    /// Kept while the cover is in the window: it keeps the files it started with, even if newer ones come meanwhile.
    private var art: CoverArt?
    /// The still on screen, and the one it should be: a drawing that ends after the cover moved on is ignored.
    private var stillRequest: CoverStills.Request?
    private var wantedStill: CoverStills.Request?
    private var stillFingerprint: Int?
    private var stillDrawing: DispatchWorkItem?
    /// The share drawn, which waits for the cover to be on screen before it follows the book's.
    private var drawnShare: Double?

    private let greyLayer = CoverCopyLayer()
    private let coloredLayer = CoverCopyLayer()
    /// Anchored to the bottom, so only its bounds grow with the share and `coloredLayer` stays in place inside it.
    private let colorClip = CALayer()

    /// The segment playing or about to, whose players `playing` builds and starts.
    private var segment: CoverSegment?
    private var playing: Task<Void, Never>?
    /// Of the files in `art`.
    private var isGreyUnreadable = false
    private var artAwaited: CheckedContinuation<CoverArt?, Never>?
    /// When the color gets to the share drawn.
    private var riseEnd: CFTimeInterval = 0
    /// Takes the grey copy's player away once a rise to the top ends.
    private var greyDrop: Task<Void, Never>?
    private var hasFinaleEnded = false
    private var backgroundObservers: [any NSObjectProtocol] = []
    private var isInBackground = false
    #if os(macOS)
    private var scrollObservers: [any NSObjectProtocol] = []
    /// As of the last `refresh`.
    private var isInScrollArea = true
    #endif

    override init(frame: CGRect) {
        super.init(frame: frame)
        #if os(iOS)
        let root = layer
        isUserInteractionEnabled = false
        observeBackground()
        #else
        wantsLayer = true
        let root = layer!
        #endif
        root.masksToBounds = true
        colorClip.masksToBounds = true
        colorClip.anchorPoint = CGPoint(x: 0.5, y: 1)
        root.addSublayer(greyLayer)
        root.addSublayer(colorClip)
        colorClip.addSublayer(coloredLayer)
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not supported")
    }

    deinit {
        backgroundObservers.forEach(NotificationCenter.default.removeObserver)
        #if os(macOS)
        scrollObservers.forEach(NotificationCenter.default.removeObserver)
        #endif
        artWatch?.cancel()
    }

    func update(_ content: Content) {
        guard content != self.content else { return }
        let previous = self.content
        self.content = content
        if previous?.cover != content.cover {
            reset()
        }
        if content.playback != .finale || previous?.playback != .finale {
            hasFinaleEnded = false
        }
        refresh()
    }

    #if os(iOS)
    override func didMoveToWindow() {
        super.didMoveToWindow()
        refresh()
    }

    override func layoutSubviews() {
        super.layoutSubviews()
        layoutCover()
    }

    /// The system takes the animations away in the background, so they start again on the way back.
    private func observeBackground() {
        let center = NotificationCenter.default
        backgroundObservers = [
            (UIApplication.didEnterBackgroundNotification, true),
            (UIApplication.willEnterForegroundNotification, false),
        ].map { name, isInBackground in
            center.addObserver(forName: name, object: nil, queue: .main) { [weak self] _ in
                MainActor.assumeIsolated {
                    self?.isInBackground = isInBackground
                    self?.refresh()
                }
            }
        }
    }
    #else
    /// From the top down, as the files draw.
    override var isFlipped: Bool {
        true
    }

    override func viewDidMoveToWindow() {
        super.viewDidMoveToWindow()
        followScrollArea()
        refresh()
    }

    /// A row the list moves keeps its window, so the views between the cover and its scroll view are followed again.
    override func viewDidMoveToSuperview() {
        super.viewDidMoveToSuperview()
        followScrollArea()
        refresh()
    }

    override func viewDidHide() {
        super.viewDidHide()
        refresh()
    }

    override func viewDidUnhide() {
        super.viewDidUnhide()
        refresh()
    }

    /// A List of the Mac builds rows below the window and tells SwiftUI that all of them are visible.
    private var isInScrollAreaNow: Bool {
        guard !isHiddenOrHasHiddenAncestor else { return false }
        guard enclosingScrollView != nil else { return true }
        // The same share of it as `CoverView` asks for elsewhere.
        return visibleRect.width * visibleRect.height >= bounds.width * bounds.height * 0.1
    }

    /// A row also comes into sight with no scroll: the window grows, or the rows above it change. So the frames of all that
    /// is between the cover and the scroll view are followed too.
    private func followScrollArea() {
        let center = NotificationCenter.default
        scrollObservers.forEach(center.removeObserver)
        scrollObservers = []
        guard window != nil, let scrollView = enclosingScrollView else { return }
        scroll?.follow(scrollView)
        let clipView = scrollView.contentView
        clipView.postsBoundsChangedNotifications = true
        var changes: [(Notification.Name, NSView)] = [(NSView.boundsDidChangeNotification, clipView)]
        for view in sequence(first: self as NSView, next: { $0 === clipView ? nil : $0.superview }) {
            view.postsFrameChangedNotifications = true
            changes.append((NSView.frameDidChangeNotification, view))
        }
        scrollObservers = changes.map { name, view in
            center.addObserver(forName: name, object: view, queue: .main) { [weak self] _ in
                MainActor.assumeIsolated { self?.refreshInScrollArea() }
            }
        }
    }

    private func refreshInScrollArea() {
        guard isInScrollAreaNow != isInScrollArea else { return }
        refresh()
    }

    override func layout() {
        super.layout()
        layoutCover()
    }

    /// A tap goes to the row or the card the cover is in.
    override func hitTest(_ point: NSPoint) -> NSView? {
        nil
    }
    #endif

    private var displayScale: CGFloat {
        #if os(iOS)
        traitCollection.displayScale
        #else
        window?.backingScaleFactor ?? 2
        #endif
    }

    private var isOnScreen: Bool {
        guard let content, content.isShown else { return false }
        #if os(macOS)
        return isInScrollArea
        #else
        return true
        #endif
    }

    /// What the cover plays, or nil while it rests on its still.
    private var wantedPlayback: CoverPlayback? {
        guard let content, content.isMoving, isOnScreen, window != nil, !isInBackground, !bounds.isEmpty else {
            return nil
        }
        // Paused before it ever played, it stays on its still.
        guard !isPaused || segment != nil else { return nil }
        // A book not started is grey and still.
        return content.playback == .loop && content.share <= 0 && !isAlwaysColored ? nil : content.playback
    }

    private var isPaused: Bool {
        guard let content, content.isPaused else { return false }
        return content.playback != .finale || hasFinaleEnded
    }

    private var isAlwaysColored: Bool {
        content?.cover.kind == .series
    }

    // MARK: Following the content

    private func reset() {
        dropPlayers()
        artWatch?.cancel()
        artWatch = nil
        art = nil
        stillDrawing?.cancel()
        stillDrawing = nil
        stillRequest = nil
        wantedStill = nil
        drawnShare = nil
        // The rise of the cover this view drew before must not go on over the new one.
        greyDrop?.cancel()
        greyDrop = nil
        colorClip.removeAnimation(forKey: Self.riseKey)
        riseEnd = 0
        hasFinaleEnded = false
        greyLayer.still = nil
        coloredLayer.still = nil
    }

    private func refresh() {
        guard let content else { return }
        guard window != nil else {
            dropPlayers()
            artWatch?.cancel()
            artWatch = nil
            art = nil
            return
        }
        #if os(macOS)
        isInScrollArea = isInScrollAreaNow
        #endif
        refreshStill()
        let playback = wantedPlayback
        refreshShare()
        guard let playback else {
            dropPlayers()
            endStillFinale()
            return
        }
        play(playback)
        refreshPause()
    }

    /// Not held while a segment is being built, which asks again once it shows.
    private func refreshPause() {
        guard playing == nil || !isPaused else { return }
        greyLayer.isPaused = isPaused
        coloredLayer.isPaused = isPaused
    }

    /// Reads the files, for a still to draw or a segment to play.
    private func watchArt() {
        guard artWatch == nil, let cover = content?.cover else { return }
        artWatch = CoverArtWatch(cover) { [weak self] read in
            guard let self, content?.cover == cover, self.art == nil else { return }
            onUnreadableChange?(read.isUnreadable)
            // The watch goes on: a finale waits for the files, and newer ones may be good.
            guard let art = read.art else { return }
            self.art = art
            isGreyUnreadable = false
            artWatch?.cancel()
            resumeAwaitedArt()
            refresh()
        }
    }

    // MARK: Still

    private func refreshStill() {
        // A series' cover is over a picture of the same drawing, so a scroll that only passes by it reads no file.
        guard let content, content.cover.kind != .series, let size = pictureSize else { return }
        let isBeforeFinale = content.playback == .finale && content.isMoving && !hasFinaleEnded
        let request = CoverStills.Request(
            cover: content.cover,
            segment: isBeforeFinale ? .loop : content.playback.stillSegment,
            // In steps, so a card that grows by a few points keeps its still.
            pixelWidth: Int((size.width * displayScale / 32).rounded(.up)) * 32
        )
        wantedStill = request
        // Newer files came since the still was drawn.
        let isOutdated = art.map { $0.fingerprint != stillFingerprint } ?? false
        guard request != stillRequest || isOutdated else { return }
        if let kept = CoverStills.shared.keptStill(request, of: art) {
            show(kept, for: request)
            return
        }
        guard let art else {
            watchArt()
            return
        }
        stillDrawing?.cancel()
        stillDrawing = CoverStills.shared.draw(request, of: art) { [weak self] still in
            self?.show(still, for: request)
        }
    }

    private func show(_ still: CoverStill, for request: CoverStills.Request) {
        guard request == wantedStill else { return }
        stillRequest = request
        stillFingerprint = still.fingerprint
        greyLayer.still = still.grey
        coloredLayer.still = still.colored
        refreshShare()
        endStillFinale()
    }

    // MARK: Color

    private func refreshShare() {
        guard let content, !bounds.isEmpty else { return }
        let isColored = isAlwaysColored || content.playback != .loop
        let share = isColored ? 1 : min(max(content.share, 0), 1)
        if drawnShare == nil {
            // A cover that opens on its finale raises the color from the share it was given.
            let isRising = content.playback == .finale && content.isMoving && !isAlwaysColored
            drawnShare = isRising ? min(max(content.share, 0), 1) : share
            layoutColor()
        }
        guard let previous = drawnShare, share != previous else { return }
        // Off screen it waits, so a chapter read on another page raises the color on the way back.
        guard isOnScreen || !content.isMoving else { return }
        // Nothing drawn yet: a cover that opens on its finale would raise the color before anyone sees it.
        guard !content.isMoving || coloredLayer.still != nil || coloredLayer.player != nil else { return }
        drawnShare = share
        greyDrop?.cancel()
        greyDrop = nil
        guard content.isMoving else {
            // A rise still running would otherwise take the color to the share it was going to.
            colorClip.removeAnimation(forKey: Self.riseKey)
            riseEnd = 0
            layoutColor()
            return
        }
        let from = colorClip.presentation()?.bounds ?? colorClip.bounds
        layoutColor()
        let rise = CABasicAnimation(keyPath: "bounds")
        rise.fromValue = from
        rise.toValue = colorClip.bounds
        rise.duration = Self.riseDuration(from: previous, to: share)
        rise.timingFunction = CAMediaTimingFunction(name: .easeInEaseOut)
        colorClip.add(rise, forKey: Self.riseKey)
        riseEnd = CACurrentMediaTime() + rise.duration
        if share >= 1 { dropCoveredGrey(after: rise.duration) }
    }

    private static let riseKey = "share"

    /// Nothing of the grey copy shows once the color got to the top. A later rise or another cover cancels it.
    private func dropCoveredGrey(after duration: TimeInterval) {
        greyDrop = Task { [weak self] in
            try? await Task.sleep(for: .seconds(duration))
            guard !Task.isCancelled, let self, drawnShare == 1, segment == .loop else { return }
            greyLayer.removePlayer()
        }
    }

    /// About two seconds for a whole book, less for less, and never so quick that one chapter goes unnoticed.
    private static func riseDuration(from: Double, to: Double) -> TimeInterval {
        max(2 * abs(to - from), 0.4)
    }

    // MARK: Playing

    private func play(_ playback: CoverPlayback) {
        let wanted: CoverSegment = switch playback {
        case .loop: .loop
        case .finale: hasFinaleEnded ? .finished : .finale
        case .finished: .finished
        }
        // The grey copy comes back when a chapter of a finished book is unmarked.
        let lacksGrey = segment == .loop && playing == nil && greyLayer.player == nil && needsGrey
        guard wanted != segment || lacksGrey else { return }
        let previous = segment
        segment = wanted
        playing?.cancel()
        resumeAwaitedArt()
        playing = Task { [weak self] in
            // A cover that a scroll only passes by keeps its still.
            if previous == nil, wanted != .finale {
                try? await Task.sleep(for: .milliseconds(200))
                await self?.scroll?.waitUntilStopped()
            }
            guard !Task.isCancelled, let art = await self?.artToPlay(), !Task.isCancelled else { return }
            switch wanted {
            case .loop: await self?.startLoop(art)
            case .finale: await self?.playFinale(art, skipsLoop: previous == .finished)
            case .finished: await self?.startFinished(art)
            }
            guard !Task.isCancelled else { return }
            self?.playing = nil
            self?.refreshPause()
        }
    }

    /// The files, read only now: a cover whose still is kept doesn't need them until it plays.
    private func artToPlay() async -> CoverArt? {
        if let art { return art }
        watchArt()
        return await withCheckedContinuation { artAwaited = $0 }
    }

    private func resumeAwaitedArt() {
        artAwaited?.resume(returning: art)
        artAwaited = nil
    }

    private var needsGrey: Bool {
        art?.hasGrey == true && !isGreyUnreadable && ((drawnShare ?? 0) < 1 || riseEnd > CACurrentMediaTime())
    }

    /// Always both copies, shown together so they are at the same frame: from where the colored one is, if it plays.
    private func startLoop(_ art: CoverArt) async {
        let startFrame = coloredLayer.segment == .loop ? coloredLayer.loopFrame : 0
        let scale = displayScale
        var grey: CoverPlayers.Player?
        if needsGrey {
            grey = await CoverPlayers.shared.player(.grey, of: art, segment: .loop, startFrame: startFrame, scale: scale)
        }
        let colored = await CoverPlayers.shared.player(
            .colored,
            of: art,
            segment: .loop,
            startFrame: startFrame,
            scale: scale
        )
        // Without it the cover plays in its colors over a grey still, instead of trying again on every change.
        if needsGrey, grey == nil, !Task.isCancelled { isGreyUnreadable = true }
        await scroll?.waitUntilStopped()
        guard let colored, !Task.isCancelled else { return }
        CATransaction.withoutActions {
            // The color may have reached the top meanwhile.
            if let grey, needsGrey { greyLayer.show(grey, segment: .loop, startFrame: startFrame) }
            coloredLayer.show(colored, segment: .loop, startFrame: startFrame)
        }
        refreshShare()
    }

    private func startFinished(_ art: CoverArt) async {
        let player = await CoverPlayers.shared.player(.colored, of: art, segment: .finished, scale: displayScale)
        await scroll?.waitUntilStopped()
        guard let player, !Task.isCancelled else { return }
        coloredLayer.show(player, segment: .finished)
        greyLayer.removePlayer()
    }

    /// `skipsLoop` when the finale plays again from the scene after it, which has nothing to finish first.
    private func playFinale(_ art: CoverArt, skipsLoop: Bool) async {
        if !skipsLoop, coloredLayer.segment != .loop {
            await startLoop(art)
        }
        guard !Task.isCancelled else { return }
        let riseEnd = riseEnd
        let finale = await CoverPlayers.shared.player(.colored, of: art, segment: .finale, scale: displayScale)
        if !skipsLoop {
            try? await Task.sleep(for: .seconds(max(riseEnd - CACurrentMediaTime(), 0)))
            guard !Task.isCancelled else { return }
            greyLayer.removePlayer()
            let framesLeft = art.colored.frame(of: .finale) - coloredLayer.loopFrame
            let timeLeft = framesLeft / art.colored.framerate
            let speed = max(1, timeLeft / Self.loopEndMaxDuration)
            coloredLayer.setPlayerSpeed(speed)
            try? await Task.sleep(for: .seconds(timeLeft / speed))
        }
        guard let finale, !Task.isCancelled else { return }
        coloredLayer.show(finale, segment: .finale)
        let end = CACurrentMediaTime()
            + (art.colored.durationFrameTime(forMarker: CoverSegment.finale.rawValue) ?? 0) / art.colored.framerate
        // Ready before the finale ends, which stays on its last frame until then.
        let finished = await CoverPlayers.shared.player(.colored, of: art, segment: .finished, scale: displayScale)
        try? await Task.sleep(for: .seconds(max(end - CACurrentMediaTime(), 0)))
        guard let finished, !Task.isCancelled else { return }
        coloredLayer.show(finished, segment: .finished)
        segment = .finished
        endFinale()
        refreshStill()
    }

    /// Up to four times faster, a loop of eight seconds runs to its end in two.
    private static let loopEndMaxDuration: Double = 2

    /// Where nothing moves the finale is its last picture, and it ends once that one shows.
    private func endStillFinale() {
        guard let content, content.playback == .finale, !content.isMoving, isOnScreen, window != nil,
              stillRequest != nil, stillRequest == wantedStill
        else { return }
        endFinale()
    }

    private func endFinale() {
        guard !hasFinaleEnded else { return }
        hasFinaleEnded = true
        // Not while SwiftUI updates the view.
        DispatchQueue.main.async { [weak self] in self?.onFinaleEnd?() }
    }

    private func dropPlayers() {
        playing?.cancel()
        playing = nil
        resumeAwaitedArt()
        segment = nil
        greyLayer.removePlayer()
        coloredLayer.removePlayer()
    }

    // MARK: Layout

    /// The whole picture's size: it fills the bounds, and what doesn't fit is cut from its top or its sides.
    private var pictureSize: CGSize? {
        guard let content, !bounds.isEmpty else { return nil }
        let canvas = content.cover.kind.canvasSize
        let scale = max(bounds.width / canvas.width, bounds.height / canvas.height)
        return CGSize(width: canvas.width * scale, height: canvas.height * scale)
    }

    private func layoutCover() {
        guard let size = pictureSize else { return }
        let frame = CGRect(
            x: (bounds.width - size.width) / 2,
            y: bounds.height - size.height,
            width: size.width,
            height: size.height
        )
        CATransaction.withoutActions {
            greyLayer.frame = frame
            coloredLayer.frame = frame
        }
        layoutColor()
        refresh()
    }

    private func layoutColor() {
        let height = bounds.height * (drawnShare ?? 0)
        CATransaction.withoutActions {
            colorClip.position = CGPoint(x: bounds.midX, y: bounds.maxY)
            colorClip.bounds = CGRect(x: 0, y: bounds.height - height, width: bounds.width, height: height)
        }
    }
}

/// One of the two copies: its still, under the player while it plays.
private final class CoverCopyLayer: CALayer {
    private(set) var player: LottieAnimationLayer?
    private(set) var segment: CoverSegment?
    private var shownAt: CFTimeInterval = 0
    private var startFrame: AnimationFrameTime = 0
    private var pausedAt: CFTimeInterval?

    /// Holds the player at its frame, and goes on from there.
    var isPaused: Bool {
        get { pausedAt != nil }
        set {
            guard newValue != isPaused, player != nil else { return }
            let now = CACurrentMediaTime()
            if let pausedAt { shownAt += now - pausedAt }
            pausedAt = newValue ? now : nil
            setPlayerSpeed(newValue ? 0 : 1)
        }
    }

    /// Where the loop is now. Counted here: Lottie answers with the segment's last frame while Core Animation plays it.
    var loopFrame: AnimationFrameTime {
        guard let animation = player?.animation, let length = animation.durationFrameTime(forMarker: CoverSegment.loop.rawValue)
        else { return 0 }
        let frame = startFrame + ((pausedAt ?? CACurrentMediaTime()) - shownAt) * animation.framerate
        return frame.truncatingRemainder(dividingBy: length)
    }

    override init() {
        super.init()
        contentsGravity = .resize
        // A still of the grid's size is drawn much smaller while the cards shrink.
        minificationFilter = .trilinear
    }

    override init(layer: Any) {
        super.init(layer: layer)
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not supported")
    }

    var still: CGImage? {
        didSet {
            CATransaction.withoutActions { contents = still }
        }
    }

    func show(_ player: CoverPlayers.Player, segment: CoverSegment, startFrame: AnimationFrameTime = 0) {
        CATransaction.withoutActions {
            self.player?.removeFromSuperlayer()
            addSublayer(player.layer)
            self.player = player.layer
            self.segment = segment
            shownAt = CACurrentMediaTime()
            pausedAt = nil
            self.startFrame = startFrame
            layoutPlayer()
        }
    }

    /// Goes on from the frame it is at, at another speed.
    func setPlayerSpeed(_ speed: Double) {
        guard let player else { return }
        CATransaction.withoutActions {
            let now = CACurrentMediaTime()
            player.timeOffset = player.convertTime(now, from: nil)
            player.beginTime = convertTime(now, from: nil)
            player.speed = Float(speed)
        }
    }

    func removePlayer() {
        guard let player else { return }
        CATransaction.withoutActions { player.removeFromSuperlayer() }
        self.player = nil
        segment = nil
        pausedAt = nil
    }

    override func layoutSublayers() {
        super.layoutSublayers()
        CATransaction.withoutActions { layoutPlayer() }
    }

    private func layoutPlayer() {
        guard let player, player.bounds.width > 0 else { return }
        let scale = bounds.width / player.bounds.width
        player.position = .zero
        player.transform = CATransform3DMakeScale(scale, scale, 1)
    }
}

extension CATransaction {
    /// Core Animation moves a layer to its new place by itself, which no change of a cover wants. Also commits the
    /// changes on a thread without a run loop, which doesn't by itself.
    static func withoutActions<Result>(_ changes: () -> Result) -> Result {
        begin()
        setDisableActions(true)
        defer { commit() }
        return changes()
    }
}

extension CoverKind {
    /// The size its files are drawn at.
    var canvasSize: CGSize {
        switch self {
        case .book: CGSize(width: 400, height: 600)
        case .bookHeader: CGSize(width: 640, height: 480)
        default: CGSize(width: 640, height: 360)
        }
    }
}
