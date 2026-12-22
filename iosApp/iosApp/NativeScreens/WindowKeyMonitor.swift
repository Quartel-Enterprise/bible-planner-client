import SwiftUI

#if os(macOS)
/// Listens to the key presses of the window it is in for as long as it is shown. The reading ruler, the episode player
/// and the panel of a selection use it.
struct WindowKeyMonitor: NSViewRepresentable {
    /// Where the keys may be going for the view to hear them. A text field with the focus always keeps its own.
    enum Scope {
        /// The window, or the page the view is drawn in, but not a control of it.
        case page
        /// The same, and a control of the page that isn't a text field: `onKey` then leaves it the keys it uses.
        case pageWithControls
        /// Anywhere in the window while the view shows: a list or a button with the focus too, as the sidebar has it
        /// until something else takes it. A text that is selected keeps its own.
        case window
    }

    let scope: Scope
    let onKey: (NSEvent) -> Bool

    func makeNSView(context: Context) -> MonitorView {
        MonitorView(scope: scope, onKey: onKey)
    }

    func updateNSView(_ view: MonitorView, context: Context) {
        view.scope = scope
        view.onKey = onKey
    }

    final class MonitorView: NSView {
        var scope: Scope
        var onKey: (NSEvent) -> Bool
        private var monitor: Any?

        init(scope: Scope, onKey: @escaping (NSEvent) -> Bool) {
            self.scope = scope
            self.onKey = onKey
            super.init(frame: .zero)
        }

        @available(*, unavailable)
        required init?(coder: NSCoder) {
            fatalError("init(coder:) is not supported")
        }

        override func viewDidMoveToWindow() {
            super.viewDidMoveToWindow()
            if let monitor {
                NSEvent.removeMonitor(monitor)
                self.monitor = nil
            }
            guard window != nil else { return }
            monitor = NSEvent.addLocalMonitorForEvents(matching: .keyDown) { [weak self] event in
                guard let self, event.window === self.window, self.hasTheKeys else { return event }
                return self.onKey(event) ? nil : event
            }
        }

        private var hasTheKeys: Bool {
            if scope == .window, isHiddenOrHasHiddenAncestor { return false }
            guard let window, let responder = window.firstResponder, responder !== window else { return true }
            guard let view = responder as? NSView, !(view is NSText), !(view is NSTextField) else { return false }
            switch scope {
            case .page: return !(view is NSControl) && isInPage(view)
            case .pageWithControls: return isInPage(view)
            case .window: return !view.copiesText
            }
        }

        private func isInPage(_ view: NSView) -> Bool {
            page.map { view.isDescendant(of: $0) } ?? false
        }

        /// The SwiftUI page the view is drawn in, which shares the window with the pane beside it.
        private var page: NSView? {
            var view = superview
            while let current = view {
                if String(describing: type(of: current)).contains("HostingView") { return current }
                view = current.superview
            }
            return nil
        }
    }
}

extension NSResponder {
    /// Whether it is a text field, or a text that can be selected, which SwiftUI draws in a view of its own.
    var copiesText: Bool {
        responds(to: #selector(NSText.copy(_:)))
    }
}

extension NSApplication {
    /// Ends the text selection of the window being clicked, such as a heading's, which would otherwise stay marked and
    /// take Command-C. A field being typed in keeps the focus.
    func endTextSelection() {
        guard let window = currentEvent?.window, let responder = window.firstResponder, responder.copiesText,
              (responder as? NSTextView)?.isEditable != true
        else { return }
        window.makeFirstResponder(nil)
    }
}
#endif
