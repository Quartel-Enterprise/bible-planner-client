import SwiftUI

extension View {
    /// Moves the reading ruler's band to the line under the pointer while it is over the text, and leaves it where
    /// the pointer left: a Mac's, and on an iPad a mouse's or a trackpad's, as the design asks of a tablet with a
    /// pointer (an Apple Pencil's hover counts too, which SwiftUI doesn't tell apart). Hovering takes no click, so selecting a verse and scrolling work as without the ruler. Over
    /// the room kept for the ruler's bar the band stays put, so reaching for the bar doesn't lose the line being read.
    /// Always attached and checked inside, so turning the ruler on or off keeps the view, and the text's scroll.
    func rulerPointerFollow(isEnabled: Bool, bandHeight: CGFloat, band: Binding<ReadingRulerBand>) -> some View {
        onContinuousHover(coordinateSpace: .local) { phase in
            guard isEnabled, case let .active(location) = phase, band.wrappedValue.isOverText(location.y) else { return }
            band.wrappedValue.move(to: location.y - bandHeight / 2)
        }
    }
}

/// The reading ruler's keys on a Mac: the arrows move the band one line and Escape turns the ruler off. They are read
/// from the window's key events, and only while the keys go to the reader itself: a control or a text field that has
/// the focus (a slider or a colour code in the pane beside the reader, say) and an open sheet keep theirs. Nothing on
/// iOS and iPadOS, where the arrows of a hardware keyboard keep scrolling the text.
struct ReadingRulerKeys: View {
    let lineHeight: CGFloat
    @Binding var band: ReadingRulerBand
    let onDismiss: () -> Void

    var body: some View {
        #if os(macOS)
        Color.clear
            .frame(width: 0, height: 0)
            .accessibilityHidden(true)
            .background(WindowKeyMonitor(onKey: handle))
        #endif
    }

    #if os(macOS)
    private static let escapeKeyCode: UInt16 = 53
    private static let downArrowKeyCode: UInt16 = 125
    private static let upArrowKeyCode: UInt16 = 126

    /// Whether the key was the ruler's, which the window then doesn't see.
    private func handle(_ event: NSEvent) -> Bool {
        guard let window = event.window, window.attachedSheet == nil else { return false }
        guard event.modifierFlags.intersection(.deviceIndependentFlagsMask).subtracting([.numericPad, .function]).isEmpty
        else { return false }
        switch event.keyCode {
        case Self.escapeKeyCode: onDismiss()
        case Self.upArrowKeyCode: band.step(by: -lineHeight)
        case Self.downArrowKeyCode: band.step(by: lineHeight)
        default: return false
        }
        return true
    }
    #endif
}

#if os(macOS)
/// Listens to the key presses of the window it is in for as long as it is shown, while they go to the window or to the
/// SwiftUI page the monitor is in, not to one of its controls. The reading ruler and the episode player use it.
struct WindowKeyMonitor: NSViewRepresentable {
    /// Also while a control that isn't a text field has the focus: `onKey` then leaves it the keys it uses.
    var includesControls = false
    let onKey: (NSEvent) -> Bool

    func makeNSView(context: Context) -> MonitorView {
        MonitorView(includesControls: includesControls, onKey: onKey)
    }

    func updateNSView(_ view: MonitorView, context: Context) {
        view.onKey = onKey
    }

    final class MonitorView: NSView {
        private let includesControls: Bool
        var onKey: (NSEvent) -> Bool
        private var monitor: Any?

        init(includesControls: Bool, onKey: @escaping (NSEvent) -> Bool) {
            self.includesControls = includesControls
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
                guard let self, event.window === self.window, self.hasPageTheKeys else { return event }
                return self.onKey(event) ? nil : event
            }
        }

        /// Whether the keys go to the window, or to the page itself and not a control in it.
        private var hasPageTheKeys: Bool {
            guard let window, let responder = window.firstResponder else { return true }
            if responder === window { return true }
            guard let view = responder as? NSView, !(view is NSText), !(view is NSTextField) else { return false }
            if view is NSControl, !includesControls { return false }
            return page.map { view === $0 || view.isDescendant(of: $0) } ?? false
        }

        /// The SwiftUI page the monitor is in, which a window beside a study pane shares with other pages.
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
#endif

#if os(iOS)
/// Reports the size of the window the reader is drawn in, as it lays out: a rotation and a fold both change it.
private struct WindowSizeReader: UIViewRepresentable {
    let onChange: (CGSize) -> Void

    func makeUIView(context: Context) -> ReaderView {
        ReaderView(onChange: onChange)
    }

    func updateUIView(_ view: ReaderView, context: Context) {
        view.onChange = onChange
    }

    final class ReaderView: UIView {
        var onChange: (CGSize) -> Void
        private var reportedSize: CGSize?

        init(onChange: @escaping (CGSize) -> Void) {
            self.onChange = onChange
            super.init(frame: .zero)
            isUserInteractionEnabled = false
        }

        @available(*, unavailable)
        required init?(coder: NSCoder) {
            fatalError("init(coder:) is not supported")
        }

        override func layoutSubviews() {
            super.layoutSubviews()
            report()
        }

        override func didMoveToWindow() {
            super.didMoveToWindow()
            report()
        }

        private func report() {
            guard let size = window?.bounds.size, size != reportedSize else { return }
            reportedSize = size
            let onChange = onChange
            // Why: reported after the layout pass, since changing SwiftUI state during it is not allowed.
            DispatchQueue.main.async { onChange(size) }
        }
    }
}
#endif

/// The fold of an iPhone Duo, as far as the reading ruler needs it: whether the window has one across it and whether
/// the device stands half open.
struct ReaderFold: Equatable {
    /// The fold's height in points, which nothing to read or touch rests on.
    static let height: CGFloat = 24

    /// Whether the device has a hinge that is not closed.
    var isOpen = false
    var isHalfOpen = false
    /// The window's size, which an open Duo's fold crosses at the middle.
    var windowSize = CGSize.zero

    /// The fold in the points of a view whose frame in the window is `frame`, when the device is open and held
    /// upright, so the fold runs across the text. Held on its side the fold runs between the reader and the pane
    /// beside it, and nothing of the reader crosses it.
    func range(in frame: CGRect) -> ClosedRange<CGFloat>? {
        guard isOpen, windowSize.height > windowSize.width else { return nil }
        let top = windowSize.height / 2 - Self.height / 2 - frame.minY
        return top ... top + Self.height
    }
}

extension View {
    /// Keeps `fold` on the device's hinge and the window's size. A device with no hinge, or a system before the
    /// hinge was reported, leaves it closed.
    @ViewBuilder
    func readsReaderFold(_ fold: Binding<ReaderFold>) -> some View {
        #if os(iOS)
        if #available(iOS 27.1, *) {
            onHingeChange { _, context in
                fold.wrappedValue.isOpen = context.hinge.map { $0.status != .closed } ?? false
                fold.wrappedValue.isHalfOpen = context.hinge?.status == .partiallyOpen
            }
            .background {
                WindowSizeReader { size in
                    fold.wrappedValue.windowSize = size
                }
            }
        } else {
            self
        }
        #else
        self
        #endif
    }
}
