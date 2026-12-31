import SwiftUI
#if os(macOS)
import AppKit
#endif

extension View {
    /// What Return does in a text field of several lines. The Mac takes it as the end of the editing, which selects the
    /// whole text or drops the focus, so the next key erases it or goes nowhere: there it calls `onReturn`, or starts a
    /// line without one, as Shift+Return and Option+Return always do. iOS already starts a line.
    @ViewBuilder
    func multilineFieldReturn(_ onReturn: (() -> Void)? = nil) -> some View {
        #if os(macOS)
        onKeyPress(keys: [.return, .keypadEnter], phases: [.down, .repeat]) { press in
            guard press.modifiers.isDisjoint(with: [.command, .control]),
                  let editor = NSApp.currentEvent?.window?.firstResponder as? NSTextView,
                  // Return ends an accent or a word an input method is still composing.
                  !editor.hasMarkedText()
            else { return .ignored }
            if let onReturn, press.modifiers.isDisjoint(with: [.shift, .option]) {
                if press.phase == .down { onReturn() }
            } else {
                editor.insertNewlineIgnoringFieldEditor(nil)
            }
            return .handled
        }
        #else
        self
        #endif
    }
}

#if os(macOS)
private extension KeyEquivalent {
    /// The Enter key of a numeric keypad, which types another character than Return.
    static let keypadEnter = KeyEquivalent("\u{3}")
}
#endif
