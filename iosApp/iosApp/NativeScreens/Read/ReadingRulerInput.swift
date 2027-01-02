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
