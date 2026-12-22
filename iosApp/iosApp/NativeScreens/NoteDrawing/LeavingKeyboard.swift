#if os(iOS)
import PencilKit
import UIKit

/// Gives a note's canvas the focus once the keyboard has slid away.
///
/// Why it waits: when the focus changes hands while the keyboard slides away, SwiftUI goes on as if the keyboard were
/// up, and every screen built from then on (the study pane) ends where its top was.
///
/// One for the app, listening from its start: a canvas is often made while the keyboard is already leaving.
final class LeavingKeyboard: NSObject {
    static let shared = LeavingKeyboard()

    /// How long after its slide should end the keyboard counts as gone without a word from it: a slide cut short, as
    /// when the app goes to the background, may never tell its end.
    private static let grace: TimeInterval = 0.5

    /// The canvas that takes the focus next, the last one that asked.
    private(set) weak var waitingCanvas: PKCanvasView?

    private var isLeaving = false
    private var timeout: DispatchWorkItem?

    override private init() {
        super.init()
        for (name, selector) in [
            (UIResponder.keyboardWillShowNotification, #selector(keyboardWillShow)),
            (UIResponder.keyboardWillHideNotification, #selector(keyboardWillHide)),
            (UIResponder.keyboardDidHideNotification, #selector(keyboardDidHide)),
        ] {
            NotificationCenter.default.addObserver(self, selector: selector, name: name, object: nil)
        }
    }

    func focus(_ canvas: PKCanvasView) {
        guard canvas.isDrawingEnabled, canvas.window != nil, !canvas.isFirstResponder else { return }
        if isLeaving {
            waitingCanvas = canvas
        } else {
            canvas.becomeFirstResponder()
        }
    }

    func stopWaiting(_ canvas: PKCanvasView) {
        if waitingCanvas === canvas { waitingCanvas = nil }
    }

    @objc private func keyboardWillShow() {
        timeout?.cancel()
        isLeaving = false
        waitingCanvas = nil
    }

    @objc private func keyboardWillHide(_ notification: Notification) {
        isLeaving = true
        timeout?.cancel()
        let timeout = DispatchWorkItem { [weak self] in self?.finish() }
        self.timeout = timeout
        let slide = notification.userInfo?[UIResponder.keyboardAnimationDurationUserInfoKey] as? TimeInterval ?? 0
        DispatchQueue.main.asyncAfter(deadline: .now() + slide + Self.grace, execute: timeout)
    }

    @objc private func keyboardDidHide() {
        timeout?.cancel()
        // On the next turn, once everyone else heard that the keyboard is gone.
        let timeout = DispatchWorkItem { [weak self] in self?.finish() }
        self.timeout = timeout
        DispatchQueue.main.async(execute: timeout)
    }

    private func finish() {
        isLeaving = false
        guard let canvas = waitingCanvas else { return }
        waitingCanvas = nil
        focus(canvas)
    }
}
#endif
