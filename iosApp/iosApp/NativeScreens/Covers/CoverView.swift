import Shared
import SwiftUI

/// The illustrated cover of a book or of its series, filling the space it gets from the bottom up. Where there is none
/// (`CoverAvailability`) it is an empty tile: show something else, with a `CoverAwaiter` beside it. A series' cover goes
/// over its picture instead: it is clear until it moves, and whenever it doesn't.
///
/// Decorative: the book's name beside it is what VoiceOver reads.
struct CoverView: View {
    let cover: CoverKey
    /// The chapters read, from 0 to 1. For a cover that opens on its finale, the share the color rises from. No meaning
    /// for a series, always in full color.
    var share: Double = 1
    var playback = CoverPlayback.loop
    /// The app's own switch; the system's Reduce Motion is followed here.
    let isAnimated: Bool
    /// Holds the frame it is at, where a cover drawn small stops moving. The finale's moment goes on to its end.
    var isPaused = false
    var onFinaleEnd: () -> Void = {}
    /// Told whether its files turned out to be no drawing, each time they are read.
    var onUnreadableChange: (Bool) -> Void = { _ in }

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.isPageCovered) private var isPageCovered
    @Environment(\.coverScroll) private var scroll
    @State private var isVisible = true

    var body: some View {
        CoverCanvasView(
            content: CoverCanvas.Content(
                cover: cover,
                share: share,
                playback: playback,
                isMoving: isAnimated && !reduceMotion,
                isShown: isVisible && !isPageCovered,
                isPaused: isPaused
            ),
            scroll: scroll,
            onFinaleEnd: onFinaleEnd,
            onUnreadableChange: onUnreadableChange
        )
        .background {
            if cover.kind != .series { Rectangle().fill(.fill.tertiary) }
        }
        .onScrollVisibilityChange(threshold: 0.1) { isVisible = $0 }
        .accessibilityHidden(true)
    }
}

/// Draws nothing: stands beside what a screen shows without a cover, and lets `CoverAvailability` know when its files come.
struct CoverAwaiter: View {
    let cover: CoverKey
    var onRead: (CoverRead) -> Void = { _ in }

    @State private var watch: CoverArtWatch?

    var body: some View {
        Color.clear
            .onAppear {
                watch = CoverArtWatch(cover) { read in onRead(read) }
            }
            .onDisappear {
                watch?.cancel()
                watch = nil
            }
    }
}

#if os(iOS)
private struct CoverCanvasView: UIViewRepresentable {
    let content: CoverCanvas.Content
    let scroll: CoverScroll?
    let onFinaleEnd: () -> Void
    let onUnreadableChange: (Bool) -> Void

    func makeUIView(context: Context) -> CoverCanvas {
        CoverCanvas(frame: .zero)
    }

    func updateUIView(_ view: CoverCanvas, context: Context) {
        update(view)
    }
}
#else
private struct CoverCanvasView: NSViewRepresentable {
    let content: CoverCanvas.Content
    let scroll: CoverScroll?
    let onFinaleEnd: () -> Void
    let onUnreadableChange: (Bool) -> Void

    func makeNSView(context: Context) -> CoverCanvas {
        CoverCanvas(frame: .zero)
    }

    func updateNSView(_ view: CoverCanvas, context: Context) {
        update(view)
    }
}
#endif

private extension CoverCanvasView {
    func update(_ view: CoverCanvas) {
        view.scroll = scroll
        view.onFinaleEnd = onFinaleEnd
        view.onUnreadableChange = onUnreadableChange
        view.update(content)
    }
}
