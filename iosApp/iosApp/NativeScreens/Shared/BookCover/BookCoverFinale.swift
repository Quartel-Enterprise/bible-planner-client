import SwiftUI

/// The finale of a book's wide cover, for the one cover of a screen that plays it.
struct BookCoverFinale {
    /// The share the color rises from.
    let share: Double
    /// False while the page still goes back to its top: the cover then stays as it was before the last chapter.
    let isStarted: Bool
    /// The cover's own end, and only that: from then on the finale counts as seen.
    let onEnd: () -> Void
}

/// How far a page is into a finale the shared state asks for.
struct BookCoverFinaleStart: Equatable {
    /// The share read before the chapters that finished the book.
    var shareBefore: Double?
    var isStarted = false
}

extension BookCoverPicture {
    /// Only a finale already seen.
    func canReplay(isFinalePlaying: Bool) -> Bool {
        state.isFinaleVisible && !isFinalePlaying
    }
}

extension View {
    /// Tells the shared state that the finale it plays can't be drawn, or closing the screen would count it as seen. By the
    /// state and not as the files are read: they may have failed long before their finale was asked for.
    func tellsFinaleNotDrawn(_ isNotDrawn: Bool, onCoverFail: @escaping () -> Void) -> some View {
        onChange(of: isNotDrawn, initial: true) { _, isNotDrawn in
            if isNotDrawn { onCoverFail() }
        }
    }

    /// Takes the page back to its top when a finale is asked for, and starts it once the cover is open there. A person
    /// who scrolls away meanwhile finds it waiting at the top.
    func startsFinale(
        _ start: Binding<BookCoverFinaleStart>,
        isPlaying: Bool,
        hasCover: Bool,
        share: Double?,
        isCoverOpen: Bool,
        scrollToTop: @escaping () -> Void
    ) -> some View {
        modifier(
            StartsFinale(
                start: start,
                isPlaying: isPlaying,
                hasCover: hasCover,
                share: share,
                isCoverOpen: isCoverOpen,
                scrollToTop: scrollToTop
            )
        )
    }

    /// Makes the cover's place a button that plays the finale again. Without `replay`, or where the cover doesn't move and
    /// a tap would do nothing, nothing says there is one.
    func replaysFinale(_ replay: (() -> Void)?, isAnimated: Bool, label: String) -> some View {
        modifier(ReplaysFinale(replay: replay, isAnimated: isAnimated, label: label))
    }
}

private struct StartsFinale: ViewModifier {
    @Binding var start: BookCoverFinaleStart
    let isPlaying: Bool
    let hasCover: Bool
    let share: Double?
    let isCoverOpen: Bool
    let scrollToTop: () -> Void

    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    func body(content: Content) -> some View {
        content
            .onChange(of: isPlaying ? nil : share, initial: true) { _, share in
                // The state that asks for the finale already has every chapter read.
                if let share { start.shareBefore = share }
            }
            .onChange(of: isPlaying, initial: true) { _, isPlaying in
                if !isPlaying { start.isStarted = false }
            }
            // Its files may come after the finale was asked for, and the row to go back to comes with them.
            .onChange(of: isPlaying && hasCover, initial: true) { _, isWaiting in
                guard isWaiting, !isCoverOpen else { return }
                withAnimation(reduceMotion ? nil : .default) { scrollToTop() }
            }
            .onChange(of: isPlaying && isCoverOpen, initial: true) { _, canStart in
                if canStart { start.isStarted = true }
            }
    }
}

private struct ReplaysFinale: ViewModifier {
    let replay: (() -> Void)?
    /// The app's own switch; the system's Reduce Motion is followed here, as `CoverView` does.
    let isAnimated: Bool
    let label: String

    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    private var isEnabled: Bool {
        replay != nil && isAnimated && !reduceMotion
    }

    func body(content: Content) -> some View {
        content
            .contentShape(Rectangle())
            .onTapGesture { if isEnabled { replay?() } }
            .accessibilityElement()
            .accessibilityLabel(label)
            .accessibilityAddTraits(.isButton)
            .accessibilityAction { if isEnabled { replay?() } }
            .accessibilityHidden(!isEnabled)
    }
}
