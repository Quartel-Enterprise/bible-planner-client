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
    /// Only a finale already seen, and only where it moves: a tap would otherwise do nothing.
    func canReplay(isFinalePlaying: Bool) -> Bool {
        isAnimated && state.isFinaleVisible && !isFinalePlaying
    }
}

extension View {
    /// Takes the page back to its top when a finale is asked for, and starts it once the cover is open there. A person
    /// who scrolls away meanwhile finds it waiting at the top.
    func startsFinale(
        _ start: Binding<BookCoverFinaleStart>,
        isPlaying: Bool,
        share: Double?,
        isCoverOpen: Bool,
        scrollToTop: @escaping () -> Void
    ) -> some View {
        modifier(
            StartsFinale(start: start, isPlaying: isPlaying, share: share, isCoverOpen: isCoverOpen, scrollToTop: scrollToTop)
        )
    }

    /// Makes the cover's place a button that plays the finale again. Without `replay` nothing says there is one.
    func replaysFinale(_ replay: (() -> Void)?, label: String) -> some View {
        modifier(ReplaysFinale(replay: replay, label: label))
    }
}

private struct StartsFinale: ViewModifier {
    @Binding var start: BookCoverFinaleStart
    let isPlaying: Bool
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
                guard isPlaying else {
                    start.isStarted = false
                    return
                }
                guard !isCoverOpen else { return }
                withAnimation(reduceMotion ? nil : .default) { scrollToTop() }
            }
            .onChange(of: isPlaying && isCoverOpen, initial: true) { _, canStart in
                if canStart { start.isStarted = true }
            }
    }
}

private struct ReplaysFinale: ViewModifier {
    let replay: (() -> Void)?
    let label: String

    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    private var isEnabled: Bool {
        replay != nil && !reduceMotion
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
