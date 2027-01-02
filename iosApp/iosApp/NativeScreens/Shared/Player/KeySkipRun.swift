import SwiftUI

/// The seconds the keys skipped in a row, back when negative: skips one way add up while they go on, as a video site
/// shows them, and a skip the other way starts over.
struct KeySkipRun: Equatable {
    let seconds: Int
    /// Changes with each skip, so the time it stays on screen starts over.
    let id: Int

    static func adding(_ seconds: Int, to previous: KeySkipRun?) -> KeySkipRun {
        let isSameWay = previous.map { $0.seconds.signum() == seconds.signum() } ?? false
        return KeySkipRun(
            seconds: (isSameWay ? previous?.seconds ?? 0 : 0) + seconds,
            id: (previous?.id ?? 0) + 1
        )
    }
}

extension EnvironmentValues {
    /// What the keys are skipping now, which whichever bar shows the position draws over it.
    @Entry var keySkipRun: KeySkipRun?
}

extension View {
    /// Gives the run to the position bars inside, and ends it a moment after the last skip.
    func showsKeySkips(_ run: Binding<KeySkipRun?>) -> some View {
        environment(\.keySkipRun, run.wrappedValue)
            .task(id: run.wrappedValue?.id) {
                guard run.wrappedValue != nil else { return }
                try? await Task.sleep(for: .milliseconds(700))
                guard !Task.isCancelled else { return }
                run.wrappedValue = nil
            }
    }
}

/// "-10" or "+10" over a position bar, in its thumb's place, while the keys skip, as a video site shows it. It spans the
/// bar it follows and stays whole at both ends.
struct KeySkipBubble: View {
    let run: KeySkipRun
    let fraction: Double
    /// Where the bar's line is from the top, when it isn't in the middle.
    var lineY: CGFloat? = nil
    /// Whether what goes past the bar's bottom is cut, so the bubble rises to stay whole.
    var isCutBelow = false

    @State private var bubbleSize: CGSize = .zero

    var body: some View {
        GeometryReader { proxy in
            let edge = bubbleSize.width / 2
            let middle = lineY ?? proxy.size.height / 2
            let center = proxy.size.width * min(max(fraction, 0), 1)
            Text(verbatim: run.seconds > 0 ? "+\(run.seconds)" : "\(run.seconds)")
                .font(.caption.weight(.bold))
                .monospacedDigit()
                .foregroundStyle(.white)
                .fixedSize()
                .padding(.horizontal, 10)
                .padding(.vertical, 4)
                .background(Color.accentColor, in: Capsule())
                .onGeometryChange(for: CGSize.self) { $0.size } action: { bubbleSize = $0 }
                .position(
                    x: min(max(center, edge), max(proxy.size.width - edge, edge)),
                    y: isCutBelow ? min(middle, proxy.size.height - bubbleSize.height / 2) : middle
                )
        }
        .allowsHitTesting(false)
        .accessibilityHidden(true)
    }
}
