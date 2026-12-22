#if os(iOS)
import PencilKit
import Shared
import SwiftUI

/// An Apple Pencil drawn over the verses, which highlights the words from where it went down to where it lifts. A finger
/// never reaches it, and away from the words it only keeps the Pencil from scrolling the text. A canvas is out of its
/// reach, wherever it is: the Pencil writes there.
struct PencilHighlightGesture: UIGestureRecognizerRepresentable {
    final class Coordinator: PhraseGestureCoordinator {
        /// The words the Pencil went down on, or nothing away from them.
        private(set) var start: (chapter: ChapterRef, position: VersePosition)?

        func gestureRecognizer(_ gestureRecognizer: UIGestureRecognizer, shouldReceive touch: UITouch) -> Bool {
            guard gestureRecognizer.numberOfTouches == 0, touch.view?.isInCanvas != true else { return false }
            let point = converter.convert(globalPoint: touch.location(in: nil), to: .local)
            guard context.handle(at: point, reach: PhraseHandleReach.drag) == nil else { return false }
            start = context.placements.strokeStart(at: point)
            (gestureRecognizer as? PencilStrokeRecognizer)?.movementToBegin = start == nil
                ? PencilHighlightGesture.movementOffWords
                : PencilHighlightGesture.movementOnWords
            return true
        }

        /// From the screen's edge the Pencil swipes back, as a finger does.
        func gestureRecognizer(
            _: UIGestureRecognizer,
            shouldRequireFailureOf otherGestureRecognizer: UIGestureRecognizer
        ) -> Bool {
            otherGestureRecognizer is UIScreenEdgePanGestureRecognizer
        }

        /// The scroll waits for the Pencil. SwiftUI's own recognizer isn't a pan, so no button does.
        func gestureRecognizer(
            _: UIGestureRecognizer,
            shouldBeRequiredToFailBy otherGestureRecognizer: UIGestureRecognizer
        ) -> Bool {
            otherGestureRecognizer is UIPanGestureRecognizer
                && !(otherGestureRecognizer is UIScreenEdgePanGestureRecognizer)
        }

        /// The stroke up to where the Pencil is now, or nothing for one that didn't start on words.
        func phrase() -> PhraseSelection? {
            guard let start else { return nil }
            let end = context.placements.position(in: ReadChapterKey(start.chapter), closestTo: converter.localLocation)
            return PhraseSelection(chapter: start.chapter, start: start.position, end: end ?? start.position)
        }
    }

    /// Half of what makes a finger's drag: the tip of a Pencil is steadier.
    private static let movementOnWords: CGFloat = 5
    /// Over a button a hand that trembles still taps.
    private static let movementOffWords: CGFloat = 10

    let context: PhraseGestureContext

    func makeCoordinator(converter: CoordinateSpaceConverter) -> Coordinator {
        Coordinator(converter: converter, context: context)
    }

    func makeUIGestureRecognizer(context: Context) -> PencilStrokeRecognizer {
        let recognizer = PencilStrokeRecognizer()
        let stroke = self.context.placements.pencilStroke
        recognizer.delegate = context.coordinator
        recognizer.onTouchDown = stroke.touchDown
        recognizer.onTouchUp = stroke.touchUp
        return recognizer
    }

    func updateUIGestureRecognizer(_: PencilStrokeRecognizer, context: Context) {
        context.coordinator.context = self.context
    }

    func handleUIGestureRecognizerAction(_ recognizer: PencilStrokeRecognizer, context: Context) {
        let stroke = self.context.placements.pencilStroke
        guard let phrase = context.coordinator.phrase() else { return }
        switch recognizer.state {
        case .began, .changed:
            stroke.mark(phrase)
        case .ended:
            stroke.lift()
            self.context.onEvent(
                ReadPhraseUiEventOnStylusStroke(chapter: phrase.chapter, start: phrase.start, end: phrase.end)
            )
        default:
            stroke.clear()
        }
    }
}

extension UIView {
    /// Whether this view is what a Pencil writes on, or a part of it.
    var isInCanvas: Bool {
        sequence(first: self, next: \.superview).contains { $0 is PKCanvasView }
    }
}
#endif
