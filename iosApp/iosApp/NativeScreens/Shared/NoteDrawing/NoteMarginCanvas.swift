#if os(iOS)
import PencilKit
import SwiftUI

/// Places a verse's canvas in the reader's margin. The canvas reaches a little below its place, where it takes no
/// touch, so the tail of a stroke shows while it is drawn; the place grows once the Pencil lifts.
///
/// The canvas is on screen only while it is written on: with one for each verse, PencilKit stops drawing the ink of all
/// of them, and of the note's sheet over them. The others show a picture of theirs.
struct NoteMarginCanvas: UIViewRepresentable {
    /// Makes the canvas the first time, so it is asked for here and not in a view's body.
    let model: () -> NoteCanvasModel
    let liveCanvases: NoteLiveCanvases
    /// What the margin shows over the ink takes this much.
    let roomAboveInk: CGFloat

    func makeUIView(context _: Context) -> NoteMarginPaper {
        NoteMarginPaper(liveCanvases: liveCanvases)
    }

    func updateUIView(_ paper: NoteMarginPaper, context _: Context) {
        let canvas = model().canvas
        // A cell can stay while its canvas is another, and one nobody listens to would lose what is written on it.
        paper.canvas = canvas
        guard canvas.roomAboveInk != roomAboveInk else { return }
        canvas.roomAboveInk = roomAboveInk
        canvas.fitContent()
    }
}

/// The few canvases of the margin that are on screen, the last touched ones.
final class NoteLiveCanvases {
    /// More than one, so a hand resting on another verse never takes the canvas from under the Pencil.
    private static let limit = 3

    private var papers: [NoteMarginPaper] = []

    fileprivate func add(_ paper: NoteMarginPaper) {
        papers.removeAll { $0 === paper }
        papers.append(paper)
        while papers.count > Self.limit, let idle = papers.dropLast().firstIndex(where: { !$0.isInUse }) {
            papers.remove(at: idle).putCanvasAway()
        }
    }

    fileprivate func remove(_ paper: NoteMarginPaper) {
        papers.removeAll { $0 === paper }
    }
}

/// A verse's place in the margin: a picture of its ink, or the canvas itself from the touch that may write on it.
final class NoteMarginPaper: UIView {
    private static let roomBelow: CGFloat = 40
    /// The bounds PencilKit gives a drawing cut the edge of its lines.
    private static let roomAroundInk: CGFloat = 4

    var canvas: NoteCanvasUIView? {
        didSet {
            guard canvas !== oldValue else { return }
            if oldValue?.superview === self { oldValue?.removeFromSuperview() }
            liveCanvases.remove(self)
            fitCanvas()
            canvas?.onContentChange = { [weak self] in self?.contentDidChange() }
            canvas?.onRender = { [weak self] in self?.inkDidRender() }
            // One being written on moves from the view it was in to the one that takes its place.
            if canvas?.superview != nil { takeCanvasOut() }
            drawInk()
        }
    }

    fileprivate var isInUse: Bool {
        guard let canvas else { return false }
        return canvas.isFirstResponder || LeavingKeyboard.shared.waitingCanvas === canvas
            || [.began, .changed].contains(canvas.drawingGestureRecognizer.state)
    }

    private let liveCanvases: NoteLiveCanvases
    private let ink = UIImageView()

    private var isLive: Bool {
        canvas?.superview === self
    }

    init(liveCanvases: NoteLiveCanvases) {
        self.liveCanvases = liveCanvases
        super.init(frame: .zero)
        addSubview(ink)
        registerForTraitChanges([UITraitUserInterfaceStyle.self, UITraitDisplayScale.self]) { (paper: Self, _) in
            paper.drawInk()
        }
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not supported")
    }

    override func layoutSubviews() {
        super.layoutSubviews()
        fitCanvas()
    }

    override func willMove(toWindow newWindow: UIWindow?) {
        super.willMove(toWindow: newWindow)
        if newWindow == nil { liveCanvases.remove(self) }
    }

    /// Before the touch is handed out, so the canvas gets the whole of it, whether it writes, scrolls or taps.
    override func hitTest(_ point: CGPoint, with event: UIEvent?) -> UIView? {
        guard self.point(inside: point, with: event), let canvas else { return nil }
        if event?.type == .touches { takeCanvasOut() }
        return isLive ? canvas.hitTest(convert(point, to: canvas), with: event) : self
    }

    fileprivate func putCanvasAway() {
        guard isLive else { return }
        canvas?.removeFromSuperview()
        drawInk()
    }

    private func takeCanvasOut() {
        guard let canvas else { return }
        if !isLive {
            addSubview(canvas)
            // Now, since it sets its drawing again as it is laid out, which would cut a stroke already started.
            canvas.layoutIfNeeded()
        }
        liveCanvases.add(self)
    }

    /// Off the screen too, where nothing else lays the canvas out: the margin makes room by where its ink ends.
    private func fitCanvas() {
        guard let canvas else { return }
        var frame = CGRect(x: 0, y: 0, width: bounds.width, height: bounds.height + Self.roomBelow)
        // One that shrinks as an undo takes a stroke keeps showing it. The place takes no touch below its own end.
        if isLive, canvas.frame.width == frame.width { frame.size.height = max(frame.height, canvas.frame.height) }
        guard canvas.frame != frame else { return }
        canvas.frame = frame
        canvas.fitContent()
    }

    private func contentDidChange() {
        // The canvas shows its own, once it has drawn it.
        if !isLive { drawInk() }
    }

    private func inkDidRender() {
        if isLive { ink.image = nil }
    }

    private func drawInk() {
        guard let canvas, !isLive, bounds.width > 0, !canvas.drawing.strokes.isEmpty else {
            if !isLive { ink.image = nil }
            return
        }
        let drawing = canvas.drawing
        let zoom = canvas.zoomScale
        let area = drawing.bounds.insetBy(dx: -Self.roomAroundInk, dy: -Self.roomAroundInk)
        traitCollection.performAsCurrent {
            ink.image = drawing.image(from: area, scale: traitCollection.displayScale * max(zoom, 1))
        }
        ink.frame = area
            .applying(CGAffineTransform(scaleX: zoom, y: zoom))
            .offsetBy(dx: -canvas.contentOffset.x, dy: -canvas.contentOffset.y)
    }
}
#endif
