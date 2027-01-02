import SwiftUI

/// Tells the covers of a list when it stops. Handing a cover's layers to the system takes the main thread more than a
/// frame, so the covers a scroll brings show their stills and start to move once it is over; the others go on moving.
@MainActor
final class CoverScroll {
    private var isScrolling = false
    private var waiting: [CheckedContinuation<Void, Never>] = []

    fileprivate func setScrolling(_ isScrolling: Bool) {
        self.isScrolling = isScrolling
        guard !isScrolling else { return }
        let waiting = waiting
        self.waiting = []
        waiting.forEach { $0.resume() }
    }

    #if os(macOS)
    private weak var followed: NSScrollView?
    private var follower: (any NSObjectProtocol)?
    private var stop: Task<Void, Never>?

    /// A List of the Mac never tells SwiftUI that it scrolls, so a cover in it hands its scroll view over. The scroll is
    /// over a moment after its last move: a mouse wheel doesn't say that it stopped, and a cover may only come after a
    /// trackpad said that it started.
    func follow(_ scrollView: NSScrollView) {
        guard followed !== scrollView else { return }
        follower.map(NotificationCenter.default.removeObserver)
        followed = scrollView
        follower = NotificationCenter.default.addObserver(
            forName: NSScrollView.didLiveScrollNotification,
            object: scrollView,
            queue: .main
        ) { [weak self] _ in
            MainActor.assumeIsolated { self?.keepScrolling() }
        }
    }

    private func keepScrolling() {
        setScrolling(true)
        stop?.cancel()
        stop = Task { [weak self] in
            try? await Task.sleep(for: .milliseconds(150))
            guard !Task.isCancelled else { return }
            self?.setScrolling(false)
        }
    }

    deinit {
        follower.map(NotificationCenter.default.removeObserver)
    }
    #endif

    func waitUntilStopped() async {
        while isScrolling {
            await withCheckedContinuation { waiting.append($0) }
        }
    }
}

extension EnvironmentValues {
    /// The scroll the covers are in, nil where they stand still on the page.
    @Entry var coverScroll: CoverScroll?
}

extension View {
    /// On a list or a scroll view with covers, so they never slow it down. `shared` is for one that has a cover over it
    /// too, which then gets the same from `coverScroll`.
    func scrollsCovers(_ shared: CoverScroll? = nil) -> some View {
        modifier(ScrollsCovers(shared: shared))
    }
}

private struct ScrollsCovers: ViewModifier {
    let shared: CoverScroll?
    @State private var own = CoverScroll()

    private var scroll: CoverScroll {
        shared ?? own
    }

    func body(content: Content) -> some View {
        content
            .environment(\.coverScroll, scroll)
            .onScrollPhaseChange { _, phase in
                scroll.setScrolling(phase.isScrolling)
            }
            // A list that leaves while it scrolls never says that it stopped.
            .onDisappear { scroll.setScrolling(false) }
    }
}
