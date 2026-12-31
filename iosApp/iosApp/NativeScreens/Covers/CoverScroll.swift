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
    /// On a list or a scroll view with covers, so they never slow it down.
    func scrollsCovers() -> some View {
        modifier(ScrollsCovers())
    }
}

private struct ScrollsCovers: ViewModifier {
    @State private var scroll = CoverScroll()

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
