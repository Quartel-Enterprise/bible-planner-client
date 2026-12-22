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
            .background(WindowKeyMonitor(scope: .page, onKey: handle))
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

#if os(iOS)
private typealias WindowSizeRepresentable = UIViewRepresentable
#else
private typealias WindowSizeRepresentable = NSViewRepresentable
#endif

/// Reports the size of the window the reader is drawn in, as it lays out: a rotation and a fold both change it.
struct WindowSizeReader: WindowSizeRepresentable {
    let onChange: (CGSize) -> Void

    #if os(iOS)
    func makeUIView(context: Context) -> ReaderView {
        ReaderView(onChange: onChange)
    }

    func updateUIView(_ view: ReaderView, context: Context) {
        view.onChange = onChange
    }
    #else
    func makeNSView(context: Context) -> ReaderView {
        ReaderView(onChange: onChange)
    }

    func updateNSView(_ view: ReaderView, context: Context) {
        view.onChange = onChange
    }
    #endif

    final class ReaderView: PlatformView {
        var onChange: (CGSize) -> Void
        private var reportedSize: CGSize?

        init(onChange: @escaping (CGSize) -> Void) {
            self.onChange = onChange
            super.init(frame: .zero)
            #if os(iOS)
            isUserInteractionEnabled = false
            #endif
        }

        @available(*, unavailable)
        required init?(coder: NSCoder) {
            fatalError("init(coder:) is not supported")
        }

        #if os(iOS)
        override func layoutSubviews() {
            super.layoutSubviews()
            report(window?.bounds.size)
        }

        override func didMoveToWindow() {
            super.didMoveToWindow()
            report(window?.bounds.size)
        }
        #else
        override func setFrameSize(_ newSize: NSSize) {
            super.setFrameSize(newSize)
            report(window?.frame.size)
        }

        override func viewDidMoveToWindow() {
            super.viewDidMoveToWindow()
            report(window?.frame.size)
        }
        #endif

        private func report(_ size: CGSize?) {
            guard let size, size != reportedSize else { return }
            reportedSize = size
            let onChange = onChange
            // Why: reported after the layout pass, since changing SwiftUI state during it is not allowed.
            DispatchQueue.main.async { onChange(size) }
        }
    }
}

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
