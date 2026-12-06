import SwiftUI

/// Where the reading ruler's band sits over the text, in the overlay's own points. Held by the reader, since on a
/// wide layout the band is moved from outside the overlay too: by the pointer over the text and by the keyboard. The
/// overlay hands it the bounds it last drew with, so every move is kept within them.
struct ReadingRulerBand: Equatable {
    /// Where the band starts: just below the top of the text, which the overlay starts at (the navigation bar is
    /// above it), so the band never opens hidden under the bar.
    static let initialOffset: CGFloat = 24
    static let extraHeight: CGFloat = 14

    /// Nil until the person moves the band, while it sits at its starting place.
    var offset: CGFloat?
    var bounds: ReadingRulerBounds?

    /// Where the band is drawn: its offset kept within the bounds.
    var resolvedOffset: CGFloat {
        let wanted = offset ?? Self.initialOffset
        return bounds?.clamped(wanted) ?? wanted
    }

    /// Whether a point of the pane is over the text rather than the room kept at the bottom for the ruler's bar.
    func isOverText(_ y: CGFloat) -> Bool {
        guard let bounds else { return false }
        return y <= bounds.height - bounds.bottomReserve
    }

    mutating func move(to wanted: CGFloat) {
        offset = bounds?.clamped(wanted) ?? wanted
    }

    /// Moves the band a distance from where it is drawn, such as a line for a key or a VoiceOver swipe.
    mutating func step(by distance: CGFloat) {
        let from = resolvedOffset
        offset = bounds?.stepped(from: from, by: distance) ?? from + distance
    }

    static func height(lineHeight: CGFloat, lines: Int) -> CGFloat {
        lineHeight * CGFloat(lines) + extraHeight
    }
}

/// Dims the text around a band a few lines tall, which follows the reader's eye; only its controls take touches, so
/// the verses under the dimmed area stay tappable.
///
/// On an iPhone held upright the band carries its grip and its close button, both in the tint. Laid out wide the band
/// belongs to Scripture: it spans the reading pane and nothing else dims, its grip is neutral glass at the pane's
/// outer edge, and its height and the way out are in `ReadingRulerBar`, which the reader floats at the bottom of the
/// pane over its other overlays, so the read button stays the reader's one filled control.
struct ReadingRulerOverlay: View {
    enum Layout: Equatable {
        /// An iPhone held upright: the grip and the close button ride on the band.
        case phone
        /// A wide reader: a neutral grip (none where a pointer moves the band) and the floating bar.
        case pane(showsGrip: Bool)
    }

    private static let scrimOpacity = 0.45
    /// The room the floating bar takes at the bottom of the pane, which the band stops above.
    static let barReserve: CGFloat = 72

    let lineHeight: CGFloat
    let lines: Int
    let layout: Layout
    let strings: ReadText
    @Binding var band: ReadingRulerBand
    /// How far the floating bar is lifted, over the listening overlay or the day's banner, which the band stops above.
    let barLift: CGFloat
    /// The fold of an open iPhone Duo held upright, in the overlay's points, which the band never rests on.
    let foldRange: ClosedRange<CGFloat>?
    /// Whether the band stays above `foldRange`: the device stands half open, and its lower half lies flat.
    let staysAboveFold: Bool
    let onDismiss: () -> Void

    @State private var dragStartOffset: CGFloat?

    var body: some View {
        GeometryReader { proxy in
            let bandHeight = ReadingRulerBand.height(lineHeight: lineHeight, lines: lines)
            let bounds = ReadingRulerBounds(
                height: proxy.size.height,
                bandHeight: bandHeight,
                bottomReserve: layout == .phone ? 0 : Self.barReserve + barLift,
                foldRange: foldRange,
                staysAboveFold: staysAboveFold
            )
            let offset = bounds.clamped(band.offset ?? ReadingRulerBand.initialOffset)
            ZStack(alignment: .top) {
                VStack(spacing: 0) {
                    scrim.frame(height: offset)
                    Color.clear.frame(height: bandHeight)
                    scrim
                }
                .allowsHitTesting(false)
                .accessibilityHidden(true)
                bandControls(offset: offset, bounds: bounds)
                    .frame(height: bandHeight)
                    .offset(y: offset)
            }
            .onChange(of: bounds, initial: true) { _, bounds in
                band.bounds = bounds
            }
        }
    }

    private var scrim: some View {
        Color.black.opacity(Self.scrimOpacity)
    }

    @ViewBuilder
    private func bandControls(offset: CGFloat, bounds: ReadingRulerBounds) -> some View {
        switch layout {
        case .phone:
            HStack {
                grip(offset: offset, bounds: bounds) { phoneGrip }
                Spacer()
                dismissButton
            }
        case .pane(showsGrip: true):
            HStack {
                grip(offset: offset, bounds: bounds) { paneGrip }
                Spacer()
            }
        case .pane(showsGrip: false):
            EmptyView()
        }
    }

    private var phoneGrip: some View {
        RoundedRectangle(cornerRadius: 7)
            .fill(Color.accentColor)
            .frame(width: 22, height: 26)
            .overlay {
                VStack(spacing: 3) {
                    Capsule().frame(width: 10, height: 1.5)
                    Capsule().frame(width: 10, height: 1.5)
                }
                .foregroundStyle(.white)
            }
            .shadow(radius: 2, y: 1)
    }

    private var paneGrip: some View {
        VStack(spacing: 4) {
            Capsule().frame(width: 10, height: 2)
            Capsule().frame(width: 10, height: 2)
        }
        .foregroundStyle(.primary)
        .frame(width: 24, height: 40)
        .glassCard(cornerRadius: 12)
    }

    private func grip(offset: CGFloat, bounds: ReadingRulerBounds, @ViewBuilder label: () -> some View) -> some View {
        label()
            .frame(width: 44, height: 44)
            .contentShape(Rectangle())
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onChanged { value in
                        let start = dragStartOffset ?? offset
                        dragStartOffset = start
                        band.offset = bounds.clamped(start + value.translation.height)
                    }
                    .onEnded { _ in
                        dragStartOffset = nil
                    }
            )
            .accessibilityElement()
            .accessibilityLabel(strings.text("reading_ruler"))
            .accessibilityHint(strings.text("reading_ruler_hint"))
            .accessibilityAdjustableAction { direction in
                switch direction {
                case .increment: band.step(by: -lineHeight)
                case .decrement: band.step(by: lineHeight)
                @unknown default: break
                }
            }
    }

    private var dismissButton: some View {
        Button(action: onDismiss) {
            Image(systemName: "xmark")
                .font(.system(size: 10, weight: .bold))
                .foregroundStyle(.white)
                .frame(width: 20, height: 20)
                .background(Color.accentColor, in: Circle())
                .shadow(radius: 2, y: 1)
                .frame(width: 44, height: 44)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(strings.text("dismiss_ruler"))
    }
}

/// How far the band may go: within the overlay, above the floating bar's room, and never resting on a fold.
struct ReadingRulerBounds: Equatable {
    let height: CGFloat
    let bandHeight: CGFloat
    let bottomReserve: CGFloat
    let foldRange: ClosedRange<CGFloat>?
    let staysAboveFold: Bool

    /// A step from `offset`, which crosses a fold whole: a line's step would otherwise snap back to the side it left.
    /// A step that only reaches the fold stops beside it first, so no line next to the fold is skipped.
    func stepped(from offset: CGFloat, by distance: CGFloat) -> CGFloat {
        let wanted = clamped(offset + distance)
        guard let foldRange, !staysAboveFold else { return wanted }
        if distance > 0, wanted <= offset, foldRange.upperBound > offset, foldRange.upperBound <= lastOffset {
            return foldRange.upperBound
        }
        let lastAboveFold = max(0, foldRange.lowerBound - bandHeight)
        if distance < 0, wanted >= offset, lastAboveFold < offset {
            return lastAboveFold
        }
        return wanted
    }

    private var lastOffset: CGFloat {
        max(0, height - bottomReserve - bandHeight)
    }

    func clamped(_ offset: CGFloat) -> CGFloat {
        var last = lastOffset
        guard let foldRange else { return min(max(offset, 0), last) }
        let lastAboveFold = max(0, foldRange.lowerBound - bandHeight)
        if staysAboveFold {
            last = min(last, lastAboveFold)
        }
        let clamped = min(max(offset, 0), last)
        let restsOnFold = clamped < foldRange.upperBound && clamped + bandHeight > foldRange.lowerBound
        guard restsOnFold else { return clamped }
        // The band jumps to the side of the fold most of it is on, when there is room for it below.
        let isMostlyBelow = clamped + bandHeight / 2 > (foldRange.lowerBound + foldRange.upperBound) / 2
        return isMostlyBelow && foldRange.upperBound <= last ? foldRange.upperBound : lastAboveFold
    }
}
