#if os(iOS)
import SwiftUI

/// Ends the system's selection of a text, such as a section heading's, on a tap anywhere else in the reader. SwiftUI
/// never ends the selection of a `textSelection` text by itself, unless another one is selected.
final class TextSelectionEnd {
    static let shared = TextSelectionEnd()

    /// The view that holds the selection the last touch began away from.
    private weak var selectedText: UIView?

    /// Whether the touch on the screen began away from a selected text, whose selection a tap then ends.
    private(set) var isTouchEnding = false
    private var isTouchStoppingScroll = false

    /// Whether a tap on the text does anything else. One that ends a selection, or that stops the text while it still
    /// scrolls, is only that. The buttons in the text and over it answer to every tap.
    var takesTap: Bool {
        !isTouchEnding && !isTouchStoppingScroll
    }

    fileprivate func touchBegan(_ touch: UITouch, in reader: UIView) {
        let scrolls = touch.view?.enclosingScrollViews ?? []
        isTouchStoppingScroll = scrolls.contains { $0.isDecelerating || $0.isDragging }
        let text = Self.selectedText(in: reader)
        selectedText = text
        isTouchEnding = text.map { !$0.bounds.contains(touch.location(in: $0)) } ?? false
    }

    func endSelection() {
        guard isTouchEnding else { return }
        selectedText?.resignFirstResponder()
        selectedText = nil
    }

    /// The selected text is the first responder, and unlike a field it isn't one to type in.
    private static func selectedText(in reader: UIView) -> UIView? {
        UIResponder.current = nil
        UIApplication.shared.sendAction(#selector(UIResponder.reportAsCurrent), to: nil, from: nil, for: nil)
        guard let view = UIResponder.current as? UIView, view.isDescendant(of: reader),
              !(view is UITextField), !(view is UITextView),
              let range = (view as? any UITextInput)?.selectedTextRange, !range.isEmpty
        else { return nil }
        return view
    }
}

private extension UIResponder {
    static weak var current: UIResponder?

    /// Reaches the first responder alone, wherever it is.
    @objc func reportAsCurrent() {
        UIResponder.current = self
    }
}

extension View {
    func endsTextSelectionOnTap() -> some View {
        gesture(TextSelectionEndGesture())
    }
}

/// Watches the taps and takes none: what is under the finger still gets it.
private struct TextSelectionEndGesture: UIGestureRecognizerRepresentable {
    final class Coordinator: NSObject, UIGestureRecognizerDelegate {
        func gestureRecognizer(_ gestureRecognizer: UIGestureRecognizer, shouldReceive touch: UITouch) -> Bool {
            guard gestureRecognizer.numberOfTouches == 0, let reader = gestureRecognizer.view else { return false }
            TextSelectionEnd.shared.touchBegan(touch, in: reader)
            return TextSelectionEnd.shared.isTouchEnding
        }

        func gestureRecognizer(
            _: UIGestureRecognizer,
            shouldRecognizeSimultaneouslyWith _: UIGestureRecognizer
        ) -> Bool {
            true
        }
    }

    func makeCoordinator(converter _: CoordinateSpaceConverter) -> Coordinator {
        Coordinator()
    }

    func makeUIGestureRecognizer(context: Context) -> UITapGestureRecognizer {
        let recognizer = UITapGestureRecognizer()
        recognizer.cancelsTouchesInView = false
        recognizer.delegate = context.coordinator
        return recognizer
    }

    func handleUIGestureRecognizerAction(_ recognizer: UITapGestureRecognizer, context _: Context) {
        guard recognizer.state == .ended else { return }
        TextSelectionEnd.shared.endSelection()
    }
}
#endif
