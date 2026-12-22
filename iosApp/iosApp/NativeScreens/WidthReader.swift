import SwiftUI
#if os(macOS)
import AppKit
#endif

extension View {
    /// Keeps `isWide` on whether the view is at least `minWidth` points wide.
    func readsWidth(atLeast minWidth: CGFloat, _ isWide: Binding<Bool>) -> some View {
        #if os(iOS)
        onGeometryChange(for: Bool.self) { $0.size.width >= minWidth } action: { isWide.wrappedValue = $0 }
        #else
        modifier(SettledWidthReader(isWide: isWide) { $0 >= minWidth })
        #endif
    }

    #if os(macOS)
    /// Keeps `isRegular` on whether the view is wider than the 700 points the root splits its panes at, which a Mac
    /// window, with no size class, stands in for iOS's regular width with.
    func readsRegularWidth(_ isRegular: Binding<Bool>) -> some View {
        modifier(SettledWidthReader(isWide: isRegular) { $0 > 700 })
    }
    #endif
}

#if os(macOS)
/// Reports a width that crosses a threshold at once, except in a live resize (dragging the window's edge or the
/// sidebar's, zooming the window, hiding the sidebar), whose last width it reports when the resize ends.
///
/// A screen swaps its `List` for another layout on that report. A `List` removed in a live resize crashes the app:
/// AppKit ends the resize of the table as it leaves and asks it for its rows, which SwiftUI has already torn down.
private struct SettledWidthReader: ViewModifier {
    @Binding var isWide: Bool
    let isWideEnough: (CGFloat) -> Bool
    @State private var liveResize = LiveResizeMonitor()

    init(isWide: Binding<Bool>, isWideEnough: @escaping (CGFloat) -> Bool) {
        _isWide = isWide
        self.isWideEnough = isWideEnough
    }

    func body(content: Content) -> some View {
        content
            .onGeometryChange(for: Bool.self) { [isWideEnough] in isWideEnough($0.size.width) } action: { measured in
                liveResize.whenSettled { isWide = measured }
            }
            .background { LiveResizeProbe(monitor: liveResize) }
    }
}

/// Runs an action once the view it watches is out of any live resize, keeping only the last one asked for.
@MainActor
private final class LiveResizeMonitor {
    /// Why a view and not the window: the sidebar's divider resizes the views beside it with the window's own
    /// `inLiveResize` false.
    weak var view: NSView?
    private var pending: (() -> Void)?

    func whenSettled(_ action: @escaping () -> Void) {
        pending = action
        runIfSettled()
    }

    /// Why on the next turn: the probe hears of the end in the middle of AppKit telling every view, maybe before the
    /// list has heard.
    func liveResizeDidEnd() {
        DispatchQueue.main.async { self.runIfSettled() }
    }

    private func runIfSettled() {
        guard view?.inLiveResize != true, let action = pending else { return }
        pending = nil
        action()
    }
}

/// An empty view behind the content, which AppKit takes in and out of a live resize along with it.
private struct LiveResizeProbe: NSViewRepresentable {
    let monitor: LiveResizeMonitor

    func makeNSView(context _: Context) -> ProbeView {
        let view = ProbeView()
        view.monitor = monitor
        monitor.view = view
        return view
    }

    func updateNSView(_: ProbeView, context _: Context) {}

    final class ProbeView: NSView {
        var monitor: LiveResizeMonitor?

        override func viewDidEndLiveResize() {
            super.viewDidEndLiveResize()
            monitor?.liveResizeDidEnd()
        }

        override func hitTest(_: NSPoint) -> NSView? { nil }
    }
}
#endif
