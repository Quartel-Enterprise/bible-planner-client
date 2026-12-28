import Shared
import SwiftUI

extension View {
    /// Selecting a phrase, on the whole text. With a finger: a tap or a hold on a verse's words, a hold that goes on as a
    /// drag, and a drag of a handle. With a Mac's mouse: a click on the words, and a drag over them. An Apple Pencil's
    /// strokes highlight instead.
    func readPhraseGestures(
        placements: VerseTextPlacements,
        selection: PhraseSelectionUiModel?,
        onEvent: @escaping (any ReadUiEvent) -> Void
    ) -> some View {
        #if os(iOS)
        let context = PhraseGestureContext(placements: placements, selection: selection, onEvent: onEvent)
        return contentShape(Rectangle())
            .gesture(VerseTextTapGesture(context: context))
            .gesture(VerseTextHoldGesture(context: context))
            .gesture(PhraseHandleGesture(context: context))
            .gesture(PencilHighlightGesture(context: context))
            // A text that goes away under a finger or the Pencil may never tell how the touch ended.
            .onDisappear {
                placements.pencilStroke.clear()
                PhraseDrag.shared.isActive = false
            }
            .coordinateSpace(VerseTextPlacements.space)
        #else
        return modifier(PhraseMouseGestures(placements: placements, onEvent: onEvent))
        #endif
    }
}

/// Whether a finger or the mouse is dragging over the text to select a phrase. The panel opens at the drag's first word:
/// beside the text it would lay the words out again under the finger, and over it cover the ones the drag is going to, so
/// the root waits for the drag to end before it shows it.
final class PhraseDrag {
    static let shared = PhraseDrag()

    /// Shows the panel that waited. A drag that held none back doesn't call it.
    var onEnd: (() -> Void)?

    private var hasPanelWaiting = false

    fileprivate(set) var isActive = false {
        didSet {
            if !isActive, hasPanelWaiting {
                hasPanelWaiting = false
                onEnd?()
            }
        }
    }

    /// Whether a panel about to open has to wait for the drag to end.
    func holdBackPanelIfDragging() -> Bool {
        hasPanelWaiting = isActive
        return isActive
    }
}

#if os(iOS)
/*
 * UIKit's recognizers and not SwiftUI's gestures: only they can start after a hold and leave the scroll alone until
 * then, or take a handle's drag before the scroll and the swipe back do. None makes SwiftUI's own recognizer wait, which
 * would keep the text's buttons from firing: each only answers for touches on the words or on a handle.
 */

struct PhraseGestureContext {
    let placements: VerseTextPlacements
    let selection: PhraseSelectionUiModel?
    let onEvent: (any ReadUiEvent) -> Void

    /// The handle closest to `point`, no farther than `reach` from its dot.
    func handle(at point: CGPoint, reach: CGFloat) -> PhraseHandleGrab? {
        guard let selection else { return nil }
        let chapter = ReadChapterKey(selection.chapter)
        return [(PhraseHandle.start, selection.start, false), (PhraseHandle.end, selection.end, true)]
            .compactMap { handle, position, isEnd -> (grab: PhraseHandleGrab, distance: CGFloat)? in
                guard let caret = placements.caret(in: chapter, at: position, isEnd: isEnd) else { return nil }
                let grab = PhraseHandleGrab(
                    handle: handle,
                    chapter: selection.chapter,
                    // The finger holds the dot, while the edge it moves is on the line beside it.
                    fingerToLine: CGPoint(x: caret.midX, y: caret.midY).relative(to: point)
                )
                return (grab, PhraseHandleShape.dotCenter(caret: caret, isEnd: isEnd).distance(to: point))
            }
            .filter { $0.distance <= reach }
            .min { $0.distance < $1.distance }?
            .grab
    }
}

struct PhraseHandleGrab {
    let handle: PhraseHandle
    let chapter: ChapterRef
    let fingerToLine: CGPoint
}

enum PhraseHandleReach {
    /// The dot itself, which a tap doesn't go through.
    static let dot: CGFloat = 14
    /// The room around it a drag may start from.
    static let drag: CGFloat = 26
}

class PhraseGestureCoordinator: NSObject, UIGestureRecognizerDelegate {
    let converter: UIGestureRecognizerRepresentableCoordinateSpaceConverter
    var context: PhraseGestureContext

    init(converter: UIGestureRecognizerRepresentableCoordinateSpaceConverter, context: PhraseGestureContext) {
        self.converter = converter
        self.context = context
    }
}

/// The coordinator of a touch on a verse's words.
private class VerseTextTouchCoordinator: PhraseGestureCoordinator {
    /// The words the touch began on.
    private(set) var touched: (chapter: ChapterRef, position: VersePosition)?
    private var isPencil = false
    private var touchStart: TimeInterval = 0

    /// A touch that stops the text while it still scrolls is only that.
    func gestureRecognizer(_ gestureRecognizer: UIGestureRecognizer, shouldReceive touch: UITouch) -> Bool {
        // Another touch meanwhile, as a hand's beside the Pencil, doesn't change whose this one is.
        if gestureRecognizer.numberOfTouches == 0 {
            isPencil = touch.type == .pencil
            touchStart = touch.timestamp
        }
        let scrolls = touch.view?.enclosingScrollViews ?? []
        return !scrolls.contains { $0.isDecelerating || $0.isDragging }
    }

    /// Whether the touch is on words, and no closer than `handleReach` to a handle.
    func beginsOnWords(handleReach: CGFloat) -> Bool {
        // The hand that rests on the screen while the Pencil highlights picks no verse.
        guard isPencil || !context.placements.pencilStroke.wasDown(since: touchStart) else { return false }
        let point = converter.localLocation
        touched = context.handle(at: point, reach: handleReach) == nil ? context.placements.words(at: point) : nil
        return touched != nil
    }
}

/// A tap on a verse's words. The verse's number keeps its own tap, which selects the whole verse.
private struct VerseTextTapGesture: UIGestureRecognizerRepresentable {
    final class Coordinator: VerseTextTouchCoordinator {
        func gestureRecognizerShouldBegin(_: UIGestureRecognizer) -> Bool {
            // Why: a tap away from a selected heading only ends that selection, as it does all over the system.
            !TextSelectionEnd.shared.isTouchEnding && beginsOnWords(handleReach: PhraseHandleReach.dot)
        }
    }

    let context: PhraseGestureContext

    func makeCoordinator(converter: CoordinateSpaceConverter) -> Coordinator {
        Coordinator(converter: converter, context: context)
    }

    func makeUIGestureRecognizer(context: Context) -> UITapGestureRecognizer {
        let recognizer = UITapGestureRecognizer()
        recognizer.delegate = context.coordinator
        return recognizer
    }

    func updateUIGestureRecognizer(_: UITapGestureRecognizer, context: Context) {
        context.coordinator.context = self.context
    }

    func handleUIGestureRecognizerAction(_ recognizer: UITapGestureRecognizer, context: Context) {
        guard recognizer.state == .ended, let words = context.coordinator.touched else { return }
        self.context.onEvent(ReadPhraseUiEventOnVerseTextClick(chapter: words.chapter, position: words.position))
    }
}

/// A hold on a word, which selects it, and the drag it may go on as, which takes the phrase up to the finger.
private struct VerseTextHoldGesture: UIGestureRecognizerRepresentable {
    final class Coordinator: VerseTextTouchCoordinator {
        /// Where the word was held, and whether the finger left it. A finger at rest trembles, which must not reach the
        /// word beside it.
        var held: (chapter: ChapterRef, start: VersePosition, point: CGPoint)?
        var isMoving = false

        /// Near a handle, a finger that rests before it moves is about to drag the handle.
        func gestureRecognizerShouldBegin(_: UIGestureRecognizer) -> Bool {
            beginsOnWords(handleReach: PhraseHandleReach.drag)
        }
    }

    private static let movementToDrag: CGFloat = 10

    let context: PhraseGestureContext

    func makeCoordinator(converter: CoordinateSpaceConverter) -> Coordinator {
        Coordinator(converter: converter, context: context)
    }

    func makeUIGestureRecognizer(context: Context) -> UILongPressGestureRecognizer {
        let recognizer = UILongPressGestureRecognizer()
        recognizer.delegate = context.coordinator
        return recognizer
    }

    func updateUIGestureRecognizer(_: UILongPressGestureRecognizer, context: Context) {
        context.coordinator.context = self.context
    }

    func handleUIGestureRecognizerAction(_ recognizer: UILongPressGestureRecognizer, context: Context) {
        let coordinator = context.coordinator
        let point = context.converter.localLocation
        switch recognizer.state {
        case .began:
            guard let words = coordinator.touched else { return }
            coordinator.held = (words.chapter, words.position, point)
            coordinator.isMoving = false
            PhraseDrag.shared.isActive = true
            TextSelectionEnd.shared.endSelection()
            UIImpactFeedbackGenerator(style: .medium).impactOccurred()
            self.context.onEvent(ReadPhraseUiEventOnVerseTextHold(chapter: words.chapter, position: words.position))
        case .changed:
            guard let held = coordinator.held else { return }
            coordinator.isMoving = coordinator.isMoving || held.point.distance(to: point) > Self.movementToDrag
            guard coordinator.isMoving,
                  let end = self.context.placements.position(in: ReadChapterKey(held.chapter), closestTo: point)
            else { return }
            self.context.onEvent(ReadPhraseUiEventOnPhraseDrag(chapter: held.chapter, start: held.start, end: end))
        default:
            coordinator.held = nil
            PhraseDrag.shared.isActive = false
        }
    }
}

/// A drag of one of the phrase's handles.
private struct PhraseHandleGesture: UIGestureRecognizerRepresentable {
    final class Coordinator: PhraseGestureCoordinator {
        var grab: PhraseHandleGrab?

        /// A touch away from the handles never reaches this recognizer, so the scroll has nothing to wait for.
        func gestureRecognizer(_ gestureRecognizer: UIGestureRecognizer, shouldReceive touch: UITouch) -> Bool {
            // A second finger must not take the handle from the one that holds it.
            guard gestureRecognizer.numberOfTouches == 0 else { return false }
            let point = converter.convert(globalPoint: touch.location(in: nil), to: .local)
            grab = context.handle(at: point, reach: PhraseHandleReach.drag)
            return grab != nil
        }

        /// The scroll and the swipe back wait for the handle.
        func gestureRecognizer(
            _: UIGestureRecognizer,
            shouldBeRequiredToFailBy otherGestureRecognizer: UIGestureRecognizer
        ) -> Bool {
            otherGestureRecognizer is UIPanGestureRecognizer
        }
    }

    let context: PhraseGestureContext

    func makeCoordinator(converter: CoordinateSpaceConverter) -> Coordinator {
        Coordinator(converter: converter, context: context)
    }

    func makeUIGestureRecognizer(context: Context) -> UIPanGestureRecognizer {
        let recognizer = UIPanGestureRecognizer()
        recognizer.maximumNumberOfTouches = 1
        recognizer.delegate = context.coordinator
        return recognizer
    }

    func updateUIGestureRecognizer(_: UIPanGestureRecognizer, context: Context) {
        context.coordinator.context = self.context
    }

    func handleUIGestureRecognizerAction(_ recognizer: UIPanGestureRecognizer, context: Context) {
        guard recognizer.state == .began || recognizer.state == .changed, let grab = context.coordinator.grab
        else { return }
        let finger = context.converter.localLocation
        let point = CGPoint(x: finger.x + grab.fingerToLine.x, y: finger.y + grab.fingerToLine.y)
        guard let position = self.context.placements.position(in: ReadChapterKey(grab.chapter), closestTo: point)
        else { return }
        self.context.onEvent(
            ReadPhraseUiEventOnPhraseHandleMove(chapter: grab.chapter, handle: grab.handle, position: position)
        )
    }
}
#endif

#if os(macOS)
/// A click and a drag of the mouse, which the scroll leaves alone, so SwiftUI's own gestures do.
private struct PhraseMouseGestures: ViewModifier {
    /// Where the drag began. Not observable: only the gesture reads it.
    private final class Origin {
        /// Nothing for a drag that began off the words, which selects nothing.
        var words: (chapter: ChapterRef, position: VersePosition)?
        var isSet = false
        /// The end last sent: the pointer moves many times over one character, which changes no phrase.
        var end: VersePosition?
    }

    /// A hand that clicks moves the mouse a little.
    private static let movementToDrag: CGFloat = 4

    let placements: VerseTextPlacements
    let onEvent: (any ReadUiEvent) -> Void

    @State private var origin = Origin()
    /// Also goes back when the system ends the drag, which has no other callback.
    @GestureState private var isDragging = false

    func body(content: Content) -> some View {
        content
            .contentShape(Rectangle())
            .gesture(drag.exclusively(before: click))
            .coordinateSpace(VerseTextPlacements.space)
            .onChange(of: isDragging) { _, isDragging in
                if !isDragging {
                    end()
                }
            }
            .onDisappear(perform: end)
    }

    private var click: some Gesture {
        SpatialTapGesture(coordinateSpace: VerseTextPlacements.space).onEnded { value in
            guard let words = placements.words(at: value.location) else { return }
            NSApp.endTextSelection()
            onEvent(ReadPhraseUiEventOnVerseTextClick(chapter: words.chapter, position: words.position))
        }
    }

    private var drag: some Gesture {
        DragGesture(minimumDistance: Self.movementToDrag, coordinateSpace: VerseTextPlacements.space)
            .updating($isDragging) { _, isDragging, _ in isDragging = true }
            .onChanged { value in
                if !origin.isSet {
                    origin.words = placements.words(at: value.startLocation)
                    origin.isSet = true
                    if origin.words != nil {
                        NSApp.endTextSelection()
                    }
                }
                guard let start = origin.words,
                      let end = placements.position(in: ReadChapterKey(start.chapter), closestTo: value.location)
                else { return }
                PhraseDrag.shared.isActive = true
                guard end != origin.end else { return }
                origin.end = end
                onEvent(ReadPhraseUiEventOnPhraseDrag(chapter: start.chapter, start: start.position, end: end))
            }
    }

    private func end() {
        origin.words = nil
        origin.isSet = false
        origin.end = nil
        PhraseDrag.shared.isActive = false
    }
}
#endif
