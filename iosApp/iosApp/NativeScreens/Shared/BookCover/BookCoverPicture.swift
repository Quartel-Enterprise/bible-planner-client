import Shared
import SwiftUI

/// The wide cover of a book as its state says, for the page's top, its landscape and the window's toolbar.
struct BookCoverPicture {
    let key: CoverKey
    let state: BookCoverPresentationModel
    let isAnimated: Bool
    /// Set on the one cover of a screen that plays the finale, while the shared state asks for it.
    var finale: BookCoverFinale?
    var onUnreadableChange: (Bool) -> Void = { _ in }

    /// What a book's page has behind its content.
    static var pageColor: Color {
        #if os(iOS)
        Color(uiColor: .systemGroupedBackground)
        #else
        Color(nsColor: .textBackgroundColor)
        #endif
    }

    static func key(of book: BookId) -> CoverKey {
        CoverKey(book: book, kind: .bookHeader)
    }

    func cover(isPaused: Bool = false) -> some View {
        CoverView(
            cover: key,
            share: finale?.share ?? Double(state.readShare),
            playback: CoverPlayback(
                isFinalePlaying: finale?.isStarted == true,
                isFinaleVisible: state.isFinaleVisible
            ),
            isAnimated: isAnimated,
            isPaused: isPaused,
            onFinaleEnd: finale?.onEnd ?? {},
            onUnreadableChange: onUnreadableChange
        )
    }

    /// The cover as a card of its own, with its check.
    func card() -> some View {
        cover()
            .aspectRatio(BookCoverGeometry.cardRatio, contentMode: .fit)
            .overlay(alignment: .bottomTrailing) { check(size: 28, padding: 10) }
            .clipShape(RoundedRectangle(cornerRadius: BookCoverGeometry.cardCornerRadius, style: .continuous))
    }

    func check(size: CGFloat, padding: CGFloat) -> some View {
        ZStack {
            if state.isCheckVisible {
                CoverCheck(font: .system(size: size), padding: padding)
            }
        }
        .animation(.spring(duration: 0.4), value: state.isCheckVisible)
    }
}
