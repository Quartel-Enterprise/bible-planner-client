#if os(iOS)
import Observation
import PencilKit
import Shared
import SwiftUI
import UIKit

/// The writing surface of a handwritten note: a PencilKit canvas with the system's tool picker, its undo and redo, and
/// the shared drawing it shows and reports.
///
/// The canvas keeps its own strokes, so writing never waits for the ViewModel, which echoes each change back and also
/// changes the drawing by itself (the stored one arriving, the clear). Lives as long as its screen: what was undone
/// comes back after a look at the typed text.
///
/// The note's sheet has one with a tool picker of its own. The reader's margin has one for each verse, which share a
/// picker: it follows the canvas last written on.
@Observable
final class NoteCanvasModel: NSObject {
    private(set) var canUndo = false
    private(set) var canRedo = false
    private(set) var isEmpty = true
    /// How much of the bottom of the screen the docked tool picker covers; 0 while it floats or is away.
    private(set) var pickerRoom: CGFloat = 0

    @ObservationIgnored let canvas: NoteCanvasUIView
    @ObservationIgnored var onDrawingChange: (NoteDrawing) -> Void = { _ in }
    @ObservationIgnored var onWritingChange: (_ isWriting: Bool) -> Void = { _ in }
    /// The view `pickerRoom` is measured in.
    @ObservationIgnored fileprivate weak var roomView: UIView?

    @ObservationIgnored private let picker: PKToolPicker
    @ObservationIgnored private let isInMargin: Bool
    @ObservationIgnored private var ledger = NoteStrokeLedger()
    /// The strokes last shown or sent, to tell what the person did from PencilKit reporting what this put there.
    @ObservationIgnored private var shownStrokes: [NoteStrokeLedger.Key] = []
    @ObservationIgnored private var sentDrawings: [NoteDrawing?] = []
    @ObservationIgnored private var receivedDrawing: NoteDrawing?
    /// The width each tool last wrote with: a stroke can be reported after the person moved on to another tool.
    @ObservationIgnored private var lineWidths: [PKInkingTool.InkType: CGFloat] = [:]
    /// Whether the keyboard is sliding away, as when the typed text gives its place to the canvas.
    @ObservationIgnored private var isKeyboardLeaving = false
    @ObservationIgnored private var takesFocusAfterKeyboard = false

    /// `marginPicker` is the picker the reader's margin shares, or nil for the note's sheet.
    init(marginPicker: PKToolPicker? = nil) {
        isInMargin = marginPicker != nil
        picker = marginPicker ?? NoteToolPicker.make()
        canvas = NoteCanvasUIView(isInMargin: isInMargin)
        super.init()
        canvas.delegate = self
        // The margin's first stroke comes before its picker does, so the tool can't wait for it.
        canvas.tool = NoteToolPicker.selectedTool(of: picker)
        picker.addObserver(canvas)
        if !isInMargin { picker.addObserver(self) }
        picker.setVisible(true, forFirstResponder: canvas)
        for name in [
            Notification.Name.NSUndoManagerDidCloseUndoGroup,
            .NSUndoManagerDidUndoChange,
            .NSUndoManagerDidRedoChange,
        ] {
            NotificationCenter.default.addObserver(
                self,
                selector: #selector(undoManagerDidChange),
                name: name,
                object: canvas.undoManager
            )
        }
        for (name, selector) in [
            (UIResponder.keyboardWillShowNotification, #selector(keyboardWillShow)),
            (UIResponder.keyboardWillHideNotification, #selector(keyboardWillHide)),
            (UIResponder.keyboardDidHideNotification, #selector(keyboardDidHide)),
        ] {
            NotificationCenter.default.addObserver(self, selector: selector, name: name, object: nil)
        }
    }

    /// Whether another canvas would show the same after `receive`: nothing was written on this one, or only undone.
    var isAsStored: Bool {
        !canUndo && !canRedo && sentDrawings.isEmpty && (isEmpty || canvas.trimmedInkTop != nil)
    }

    func undo() {
        canvas.undoManager?.undo()
    }

    func redo() {
        canvas.undoManager?.redo()
    }

    /// Takes the keyboard's place, which brings the tool picker up.
    ///
    /// Why it waits: when the focus changes hands while the keyboard slides away, SwiftUI goes on as if the keyboard were
    /// up, and every screen built from then on (the study pane) ends where its top was.
    func takeFocus() {
        guard canvas.isDrawingEnabled, canvas.window != nil, !canvas.isFirstResponder else { return }
        guard !isKeyboardLeaving else {
            takesFocusAfterKeyboard = true
            return
        }
        canvas.becomeFirstResponder()
    }

    /// Gives up the focus, the one still waiting for the keyboard to be gone too.
    func giveUpFocus() {
        takesFocusAfterKeyboard = false
        canvas.resignFirstResponder()
    }

    /// Leaves the shared picker, for a canvas that goes while the others stay.
    func leavePicker() {
        giveUpFocus()
        picker.setVisible(false, forFirstResponder: canvas)
        picker.removeObserver(canvas)
    }

    /// `receive` where each pause saves: the note comes back from the storage rounded, as another object, and loading
    /// it would drop the undo and the stroke under the Pencil. A state older than what was last sent is skipped, since
    /// the one with it is on its way.
    func receiveWhileWriting(_ drawing: NoteDrawing?) {
        guard sentDrawings.isEmpty else {
            // What was sent after this one is still on its way.
            if sentDrawings.contains(where: { $0 === drawing }) { receive(drawing) }
            return
        }
        guard drawing !== receivedDrawing else { return }
        if let drawing, let receivedDrawing, drawing.isSameWritingAs(other: receivedDrawing) {
            self.receivedDrawing = drawing
            return
        }
        // Cleared or deleted somewhere else, which is not for this canvas to undo.
        if drawing == nil {
            discardStrokes()
        } else {
            receive(drawing)
        }
    }

    /// Wipes the canvas with nothing to undo back to, when its strokes have no note to be in.
    func discardStrokes() {
        sentDrawings = []
        receivedDrawing = nil
        canvas.unitWidth = nil
        canvas.unitHeight = 0
        canvas.trimmedInkTop = nil
        show(PKDrawing())
        canvas.undoManager?.removeAllActions()
        refreshUndo()
    }

    /// Shows the drawing of the ViewModel's state, unless it is one this canvas sent.
    func receive(_ drawing: NoteDrawing?) {
        if let echo = sentDrawings.firstIndex(where: { $0 === drawing }) {
            sentDrawings.removeFirst(echo + 1)
            receivedDrawing = drawing
            return
        }
        guard drawing !== receivedDrawing else { return }
        receivedDrawing = drawing
        sentDrawings = []
        let previous = canvas.drawing
        canvas.undoManager?.removeAllActions()
        if let drawing {
            // A file can hold any number; one that is no width is replaced by the view's, as on a new note.
            canvas.unitWidth = drawing.canvasWidth.isFinite && drawing.canvasWidth > 0 ? drawing.canvasWidth : nil
            canvas.unitHeight = drawing.canvasHeight.isFinite ? CGFloat(max(drawing.canvasHeight, 0)) : 0
            let pencilDrawing = ledger.pencilDrawing(from: drawing.strokes)
            canvas.trimmedInkTop = pencilDrawing.strokes.isEmpty ? nil : pencilDrawing.bounds.minY
            show(pencilDrawing)
        } else {
            show(PKDrawing())
            // The clear asks first, but what it took can still come back while the note is open.
            if !previous.strokes.isEmpty { registerUndo(to: previous) }
        }
        refreshUndo()
    }

    private func show(_ drawing: PKDrawing) {
        shownStrokes = drawing.strokes.map(NoteStrokeLedger.Key.init)
        isEmpty = drawing.strokes.isEmpty
        canvas.drawing = drawing
        canvas.fitContent()
    }

    private func registerUndo(to drawing: PKDrawing) {
        canvas.undoManager?.registerUndo(withTarget: self) { model in
            let current = model.canvas.drawing
            model.show(drawing)
            model.registerUndo(to: current)
            model.send()
        }
    }

    private func send() {
        canvas.keepUnits()
        let drawing = NoteDrawing(
            canvasWidth: canvas.unitWidth ?? canvas.bounds.width,
            canvasHeight: canvas.unitHeight,
            strokes: ledger.noteStrokes(from: canvas.drawing) { lineWidths[$0.inkType] ?? NoteToolPicker.width(of: $0) }
        )
        // The ViewModel turns a drawing with no strokes into none, so that is the echo it brings.
        sentDrawings.append(drawing.strokes.isEmpty ? nil : drawing)
        onDrawingChange(drawing)
    }

    @objc private func keyboardWillShow() {
        isKeyboardLeaving = false
        takesFocusAfterKeyboard = false
    }

    @objc private func keyboardWillHide() {
        isKeyboardLeaving = true
    }

    @objc private func keyboardDidHide() {
        isKeyboardLeaving = false
        guard takesFocusAfterKeyboard else { return }
        // On the next turn, once everyone else heard that the keyboard is gone.
        DispatchQueue.main.async { [weak self] in
            guard let self, takesFocusAfterKeyboard else { return }
            takesFocusAfterKeyboard = false
            takeFocus()
        }
    }

    @objc private func undoManagerDidChange() {
        refreshUndo()
    }

    private func refreshUndo() {
        let canUndo = canvas.undoManager?.canUndo ?? false
        let canRedo = canvas.undoManager?.canRedo ?? false
        if self.canUndo != canUndo { self.canUndo = canUndo }
        if self.canRedo != canRedo { self.canRedo = canRedo }
    }

    fileprivate func measurePicker() {
        guard let roomView, roomView.window != nil else { return }
        // Empty while the picker floats, as on an iPad, where the person moves it out of the way.
        let covered = picker.isVisible ? picker.frameObscured(in: roomView) : .null
        let room = covered.isEmpty ? 0 : max(roomView.bounds.maxY - covered.minY, 0)
        if room != pickerRoom { pickerRoom = room }
    }
}

extension NoteCanvasModel: PKCanvasViewDelegate {
    func canvasViewDidBeginUsingTool(_ canvasView: PKCanvasView) {
        onWritingChange(true)
        guard let tool = canvasView.tool as? PKInkingTool else { return }
        lineWidths[tool.inkType] = tool.width
    }

    func canvasViewDidEndUsingTool(_: PKCanvasView) {
        onWritingChange(false)
        // Once the stroke is over, so that bringing the picker up can't take it from the Pencil.
        if isInMargin { takeFocus() }
    }

    func canvasViewDidFinishRendering(_: PKCanvasView) {
        canvas.onRender?()
    }

    func canvasViewDrawingDidChange(_ canvasView: PKCanvasView) {
        let strokes = canvasView.drawing.strokes.map(NoteStrokeLedger.Key.init)
        guard strokes != shownStrokes else { return }
        shownStrokes = strokes
        isEmpty = strokes.isEmpty
        canvas.fitContent()
        send()
        refreshUndo()
    }
}

extension NoteCanvasModel: PKToolPickerObserver {
    func toolPickerFramesObscuredDidChange(_: PKToolPicker) {
        measurePicker()
    }

    func toolPickerVisibilityDidChange(_: PKToolPicker) {
        measurePicker()
    }
}

/// The system's tool picker with only what the shared format stores: a pen in the theme's ink, a marker in a highlight
/// color, and an eraser that starts by taking whole strokes. Its own menu may offer one that takes only what it
/// touches, which `NoteStrokeConverter` stores as the pieces left.
enum NoteToolPicker {
    /// The widths Android's canvas draws with.
    private static let penWidth: CGFloat = 2.5
    private static let markerWidth: CGFloat = 14

    static func width(of ink: PKInk) -> CGFloat {
        ink.inkType == .marker ? markerWidth : penWidth
    }

    static func selectedTool(of picker: PKToolPicker) -> any PKTool {
        switch picker.selectedToolItem {
        case let item as PKToolPickerInkingItem: item.inkingTool
        case let item as PKToolPickerEraserItem: item.eraserTool
        default: PKInkingTool(ink: NoteStrokeConverter.ink(tool: .pen, color: nil), width: penWidth)
        }
    }

    static func make() -> PKToolPicker {
        let pen = PKToolPickerInkingItem(
            type: .pen,
            color: NoteStrokeConverter.ink(tool: .pen, color: nil).color,
            width: penWidth
        )
        pen.allowsColorSelection = false
        let marker = PKToolPickerInkingItem(
            type: .marker,
            color: NoteStrokeConverter.ink(tool: .marker, color: NoteStrokeConverter.markerColor).color,
            width: markerWidth
        )
        marker.allowsColorSelection = false
        let picker = PKToolPicker(toolItems: [pen, marker, PKToolPickerEraserItem(type: .vector)])
        picker.showsDrawingPolicyControls = false
        return picker
    }
}

/// A PencilKit canvas drawn in the units of its note: it zooms so the width the note was first written on fills the
/// view, and scrolls with two fingers once the writing outgrows it.
///
/// In the reader's margin only the Pencil writes: a finger scrolls the text the canvas is beside, and a tap is the
/// margin's. It never scrolls there, since its place in the margin grows with the writing.
final class NoteCanvasUIView: PKCanvasView {
    /// The width of the note's canvas, nil until its first stroke, which takes the view's.
    var unitWidth: CGFloat?
    var unitHeight: CGFloat = 0

    /// In the margin, the top of a drawing that was not written there, in its units: the empty paper over it is left
    /// out, but for `roomAboveInk`.
    var trimmedInkTop: CGFloat?
    /// In points, for what the margin shows over the ink.
    var roomAboveInk: CGFloat = 0
    /// Hears where the ink ends from the canvas's top, in points; 0 with none.
    var onInkHeightChange: ((CGFloat) -> Void)?
    var onTap: (() -> Void)?
    /// Hears that the drawing or where it stands changed, in the margin.
    var onContentChange: (() -> Void)?
    /// Hears that what was drawn is on screen.
    var onRender: (() -> Void)?

    private static let roomBelowInk: CGFloat = 96
    private static let marginBelowInk: CGFloat = 16

    private let isInMargin: Bool
    private let ownUndoManager = UndoManager()
    private var fittedSize = CGSize.zero
    private var isShownInWindow = false
    /// The drawing set before the canvas is on screen, which PencilKit gets once it is.
    private var waitingDrawing: PKDrawing?

    /// Its own, so a change of the typed text is never undone from here nor the reverse.
    override var undoManager: UndoManager? { ownUndoManager }

    init(isInMargin: Bool) {
        self.isInMargin = isInMargin
        super.init(frame: .zero)
        drawingPolicy = isInMargin ? .pencilOnly : .anyInput
        backgroundColor = .clear
        isOpaque = false
        contentInsetAdjustmentBehavior = .never
        showsHorizontalScrollIndicator = false
        addGestureRecognizer(OuterPanBlocker(isPencilOnly: isInMargin))
        if isInMargin {
            isScrollEnabled = false
            showsVerticalScrollIndicator = false
            let tap = UITapGestureRecognizer(target: self, action: #selector(tapped))
            tap.allowedTouchTypes = [UITouch.TouchType.direct, .indirectPointer].map { NSNumber(value: $0.rawValue) }
            addGestureRecognizer(tap)
        } else {
            isAccessibilityElement = true
            accessibilityTraits = .allowsDirectInteraction
        }
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not supported")
    }

    override func layoutSubviews() {
        super.layoutSubviews()
        if bounds.size != fittedSize { fitContent() }
        if isInMargin { subviews.forEach(leaveFingersOut) }
        showInWindow()
    }

    /// A finger only scrolls and opens the note in the margin, where PencilKit would also select strokes under it and
    /// bring up its menu.
    private func leaveFingersOut(of view: UIView) {
        let pencil = NSNumber(value: UITouch.TouchType.pencil.rawValue)
        for recognizer in view.gestureRecognizers ?? [] where !recognizer.allowedTouchTypes.contains(pencil) {
            recognizer.isEnabled = false
        }
        view.subviews.forEach(leaveFingersOut)
    }

    override func didMoveToWindow() {
        super.didMoveToWindow()
        if window == nil { isShownInWindow = false } else { setNeedsLayout() }
    }

    /// Why: in a sheet, PencilKit leaves the whole canvas blank when it got a drawing with a marker stroke before the
    /// canvas was laid out in a window. Handing it over only then paints it.
    override var drawing: PKDrawing {
        get { waitingDrawing ?? super.drawing }
        set {
            if isShownInWindow {
                super.drawing = newValue
            } else {
                waitingDrawing = newValue
            }
        }
    }

    private func showInWindow() {
        guard !isShownInWindow, window != nil, bounds.width > 0 else { return }
        isShownInWindow = true
        let shown = drawing
        waitingDrawing = nil
        // Also one that was here before, as after a look at the typed text; what there is to undo stays.
        if !shown.strokes.isEmpty || !super.drawing.strokes.isEmpty { super.drawing = shown }
    }

    /// Called as a stroke lands: the note's canvas is the view it was first written on, tall enough for its ink.
    func keepUnits() {
        if unitWidth == nil, bounds.width > 0 { unitWidth = bounds.width }
        guard !drawing.strokes.isEmpty else { return }
        unitHeight = max(unitHeight, drawing.bounds.maxY + Self.marginBelowInk)
    }

    @objc private func tapped() {
        onTap?()
    }

    func fitContent() {
        guard bounds.width > 0 else { return }
        fittedSize = bounds.size
        let scale = unitWidth.map { bounds.width / $0 } ?? 1
        if zoomScale != scale {
            minimumZoomScale = min(scale, zoomScale)
            maximumZoomScale = max(scale, zoomScale)
            zoomScale = scale
        }
        minimumZoomScale = scale
        maximumZoomScale = scale
        let inkBottom = drawing.strokes.isEmpty ? 0 : drawing.bounds.maxY * scale
        guard !isInMargin else {
            let topTrim = trimmedInkTop.map { $0 * scale - roomAboveInk } ?? 0
            contentSize = CGSize(width: bounds.width, height: bounds.height + max(topTrim, 0))
            contentInset.top = max(-topTrim, 0)
            contentOffset = CGPoint(x: 0, y: topTrim)
            onInkHeightChange?(drawing.strokes.isEmpty ? 0 : max(inkBottom - topTrim, 0))
            onContentChange?()
            return
        }
        let inkHeight = drawing.strokes.isEmpty ? 0 : inkBottom + Self.roomBelowInk
        contentSize = CGSize(width: bounds.width, height: max(bounds.height, inkHeight))
    }
}

/// Holds back the pans of the views the canvas is in while it is being written on: a stroke down the page would
/// otherwise drag the sheet away with what was written, or scroll the text beside the margin. It never recognizes
/// anything itself, and the pans that wait for it only do so for the touches it gets: on the canvas, and in the margin
/// the Pencil's alone.
private final class OuterPanBlocker: UIGestureRecognizer, UIGestureRecognizerDelegate {
    init(isPencilOnly: Bool) {
        super.init(target: nil, action: nil)
        if isPencilOnly { allowedTouchTypes = [NSNumber(value: UITouch.TouchType.pencil.rawValue)] }
        cancelsTouchesInView = false
        delaysTouchesEnded = false
        delegate = self
    }

    override func touchesEnded(_: Set<UITouch>, with event: UIEvent) {
        failOnceLifted(event)
    }

    override func touchesCancelled(_: Set<UITouch>, with event: UIEvent) {
        failOnceLifted(event)
    }

    private func failOnceLifted(_ event: UIEvent) {
        let isTouching = event.touches(for: self)?.contains { $0.phase != .ended && $0.phase != .cancelled } ?? false
        if !isTouching { state = .failed }
    }

    func gestureRecognizer(
        _: UIGestureRecognizer,
        shouldBeRequiredToFailBy other: UIGestureRecognizer
    ) -> Bool {
        guard other is UIPanGestureRecognizer, let view, let otherView = other.view else { return false }
        return otherView !== view && view.isDescendant(of: otherView)
    }
}

/// Places a note's canvas in SwiftUI.
struct NoteCanvas: UIViewRepresentable {
    let model: NoteCanvasModel
    let isEditable: Bool
    let label: String
    /// What the empty canvas invites to, read by VoiceOver; nil once there is something on it.
    let hint: String?

    func makeUIView(context _: Context) -> UIView {
        // The canvas outlives this view, so it moves into a fresh container each time it shows.
        let container = NoteCanvasContainer()
        container.onWindow = { [weak model] in model?.takeFocus() }
        model.canvas.frame = container.bounds
        model.canvas.autoresizingMask = [.flexibleWidth, .flexibleHeight]
        container.addSubview(model.canvas)
        return container
    }

    func updateUIView(_: UIView, context _: Context) {
        let becameEditable = isEditable && !model.canvas.isDrawingEnabled
        model.canvas.isDrawingEnabled = isEditable
        model.canvas.accessibilityLabel = label
        model.canvas.accessibilityHint = hint
        // A note still loading when the canvas came up only takes writing, and the tool picker, from now on.
        if becameEditable { DispatchQueue.main.async { [weak model] in model?.takeFocus() } }
    }

    private final class NoteCanvasContainer: UIView {
        var onWindow: () -> Void = {}

        override func didMoveToWindow() {
            super.didMoveToWindow()
            guard window != nil else { return }
            // On the next turn, once the view that had the keyboard has let it go.
            DispatchQueue.main.async { [weak self] in self?.onWindow() }
        }
    }
}

/// Fills the area whose bottom the docked tool picker covers, and keeps `NoteCanvasModel.pickerRoom` on how much.
struct NotePickerRoomReader: UIViewRepresentable {
    let model: NoteCanvasModel

    func makeUIView(context _: Context) -> UIView {
        let view = RoomView()
        view.model = model
        model.roomView = view
        return view
    }

    func updateUIView(_: UIView, context _: Context) {}

    private final class RoomView: UIView {
        weak var model: NoteCanvasModel?

        override func layoutSubviews() {
            super.layoutSubviews()
            // After the layout pass, since changing SwiftUI state during it is not allowed.
            DispatchQueue.main.async { [weak self] in self?.model?.measurePicker() }
        }
    }
}
#endif
