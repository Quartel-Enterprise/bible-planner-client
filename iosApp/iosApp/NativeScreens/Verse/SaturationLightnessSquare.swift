import SwiftUI

/// The saturation and brightness of a custom highlight color, picked by touch: saturation grows to the right and
/// lightness to the top. It shows only the colors the ranges allow, so every point can be kept and the thumb never
/// jumps back. Two gradients draw it exactly: the hue at mid lightness from the least to the most saturated, under
/// white fading out from the top and black fading in to the bottom.
struct SaturationLightnessSquare: View {
    private static let midLightness = 50
    private static let accessibilityStep = 10
    private let height: CGFloat = 160
    private let thumbSize: CGFloat = 22

    let hue: Int
    let saturation: Int
    let lightness: Int
    let saturationRange: ClosedRange<Int>
    let lightnessRange: ClosedRange<Int>
    let strings: VerseText
    let onChange: (_ saturation: Int, _ lightness: Int) -> Void

    /// The last color sent, until the state brings it back: quick VoiceOver steps add up from it, and a drag sends
    /// each color once.
    @State private var sent: SentColor?
    @State private var isPressed = false

    var body: some View {
        GeometryReader { proxy in
            ZStack(alignment: .topLeading) {
                LinearGradient(
                    colors: [saturationRange.lowerBound, saturationRange.upperBound].map { stop in
                        ReadHighlight.customSwatch(hue: hue, saturation: stop, lightness: Self.midLightness)
                    },
                    startPoint: .leading,
                    endPoint: .trailing
                )
                LinearGradient(stops: lightnessStops, startPoint: .top, endPoint: .bottom)
            }
            .clipShape(RoundedRectangle(cornerRadius: 16))
            .overlay(alignment: .topLeading) {
                thumb
                    // Whole inside the square, so at an edge it sits up to half its size off the touch.
                    .offset(
                        x: (proxy.size.width - thumbSize) * fraction(saturation, in: saturationRange),
                        y: (proxy.size.height - thumbSize) * (1 - fraction(lightness, in: lightnessRange))
                    )
            }
            .contentShape(Rectangle())
            // The press itself picks the color. Seen on iOS 27: a vertical drag here does not scroll the panel.
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onChanged { gesture in
                        pick(at: gesture.location, in: proxy.size)
                        isPressed = true
                    }
                    .onEnded { _ in isPressed = false }
            )
        }
        // Left to right in every language, for the drawing and the touch alike, so the gesture's location is never
        // read in a mirrored space.
        .environment(\.layoutDirection, .leftToRight)
        .frame(height: height)
        .onChange(of: saturation) { sent = nil }
        .onChange(of: lightness) { sent = nil }
        .accessibilityElement()
        .accessibilityLabel(strings.text("saturation_brightness"))
        .accessibilityValue(strings.format("saturation_brightness_state", saturation, lightness))
        .accessibilityAction(named: strings.text("more_saturation")) { step(saturation: Self.accessibilityStep) }
        .accessibilityAction(named: strings.text("less_saturation")) { step(saturation: -Self.accessibilityStep) }
        .accessibilityAction(named: strings.text("lighter")) { step(lightness: Self.accessibilityStep) }
        .accessibilityAction(named: strings.text("darker")) { step(lightness: -Self.accessibilityStep) }
    }

    /// A white ring with a dark outline, which shows over any color of the square.
    private var thumb: some View {
        Circle()
            .strokeBorder(Color.white, lineWidth: 3)
            .padding(1)
            .overlay(Circle().strokeBorder(Color.black, lineWidth: 1))
            .frame(width: thumbSize, height: thumbSize)
            .allowsHitTesting(false)
    }

    /// Each half fades to its own color at no opacity, since fading white straight into black greys the middle.
    private var lightnessStops: [Gradient.Stop] {
        let top = Gradient.Stop(color: overlay(lightnessRange.upperBound), location: 0)
        let bottom = Gradient.Stop(color: overlay(lightnessRange.lowerBound), location: 1)
        let span = CGFloat(lightnessRange.upperBound - lightnessRange.lowerBound)
        guard span > 0 else { return [top, bottom] }
        let middle = CGFloat(lightnessRange.upperBound - Self.midLightness) / span
        guard middle > 0, middle < 1 else { return [top, bottom] }
        return [
            top,
            Gradient.Stop(color: .white.opacity(0), location: middle),
            Gradient.Stop(color: .black.opacity(0), location: middle),
            bottom,
        ]
    }

    private func overlay(_ lightness: Int) -> Color {
        let distance = Double(lightness - Self.midLightness) / Double(100 - Self.midLightness)
        return distance >= 0 ? .white.opacity(distance) : .black.opacity(-distance)
    }

    private func fraction(_ value: Int, in range: ClosedRange<Int>) -> CGFloat {
        let span = range.upperBound - range.lowerBound
        guard span > 0 else { return 0 }
        return min(max(CGFloat(value - range.lowerBound) / CGFloat(span), 0), 1)
    }

    private func value(at fraction: CGFloat, in range: ClosedRange<Int>) -> Int {
        let clamped = min(max(fraction, 0), 1)
        return range.lowerBound + Int((Double(clamped) * Double(range.upperBound - range.lowerBound)).rounded())
    }

    private func pick(at location: CGPoint, in size: CGSize) {
        guard size.width > 0, size.height > 0 else { return }
        let color = SentColor(
            saturation: value(at: location.x / size.width, in: saturationRange),
            lightness: value(at: 1 - location.y / size.height, in: lightnessRange)
        )
        // The press is sent even when nothing moved: on the thumb, after a typed code, it takes the color back.
        if !isPressed || color != current {
            send(color)
        }
    }

    private func step(saturation saturationStep: Int = 0, lightness lightnessStep: Int = 0) {
        send(
            SentColor(
                saturation: (current.saturation + saturationStep).clamped(to: saturationRange),
                lightness: (current.lightness + lightnessStep).clamped(to: lightnessRange)
            )
        )
    }

    private var current: SentColor {
        sent ?? SentColor(saturation: saturation, lightness: lightness)
    }

    private func send(_ color: SentColor) {
        sent = color
        onChange(color.saturation, color.lightness)
    }

    private struct SentColor: Equatable {
        let saturation: Int
        let lightness: Int
    }
}

private extension Int {
    func clamped(to range: ClosedRange<Int>) -> Int {
        Swift.min(Swift.max(self, range.lowerBound), range.upperBound)
    }
}
