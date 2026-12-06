import SwiftUI

extension View {
    /// Moves the reading ruler's band to the line under the pointer while it is over the text, and leaves it where
    /// the pointer left. Hovering takes no click, so selecting a verse and scrolling work as without the ruler. Over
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
/// from the window's key events, and left alone while a text field has the keys (a colour code beside the reader,
/// say) or a sheet is open, so editing there works as without the ruler. Nothing on iOS and iPadOS, where the arrows
/// of a hardware keyboard keep scrolling the text.
struct ReadingRulerKeys: View {
    let lineHeight: CGFloat
    @Binding var band: ReadingRulerBand
    let onDismiss: () -> Void

    var body: some View {
        #if os(macOS)
        Color.clear
            .frame(width: 0, height: 0)
            .accessibilityHidden(true)
            .background(KeyMonitor(onKey: handle))
        #endif
    }

    #if os(macOS)
    private static let escapeKeyCode: UInt16 = 53
    private static let downArrowKeyCode: UInt16 = 125
    private static let upArrowKeyCode: UInt16 = 126

    /// Whether the key was the ruler's, which the window then doesn't see.
    private func handle(_ event: NSEvent) -> Bool {
        guard let window = event.window, window.attachedSheet == nil, !(window.firstResponder is NSText) else {
            return false
        }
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
/// Listens to the key presses of the window it is in for as long as it is shown.
private struct KeyMonitor: NSViewRepresentable {
    let onKey: (NSEvent) -> Bool

    func makeNSView(context: Context) -> MonitorView {
        MonitorView(onKey: onKey)
    }

    func updateNSView(_ view: MonitorView, context: Context) {
        view.onKey = onKey
    }

    final class MonitorView: NSView {
        var onKey: (NSEvent) -> Bool
        private var monitor: Any?

        init(onKey: @escaping (NSEvent) -> Bool) {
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
                guard let self, event.window === self.window else { return event }
                return self.onKey(event) ? nil : event
            }
        }
    }
}
#endif

/// The fold of an iPhone Duo, as far as the reading ruler needs it: whether the window has one across it and whether
/// the device stands half open.
struct ReaderFold: Equatable {
    /// The fold's height in points, which nothing to read or touch rests on.
    private static let height: CGFloat = 24

    /// Whether the device has a hinge that is not closed.
    var isOpen = false
    var isHalfOpen = false
    /// The window's size, which an open Duo's fold crosses at the middle.
    var windowSize = CGSize.zero

    #if os(iOS)
    @MainActor static var currentWindowSize: CGSize {
        let scenes = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }
        return scenes.compactMap(\.keyWindow).first?.bounds.size ?? .zero
    }
    #endif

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
            // Read whenever the reader's own geometry changes, which a rotation and a fold both do.
            .onGeometryChange(for: CGSize.self) { _ in
                ReaderFold.currentWindowSize
            } action: { size in
                fold.wrappedValue.windowSize = size
            }
        } else {
            self
        }
        #else
        self
        #endif
    }
}
