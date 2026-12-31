import Shared
import SwiftUI

/// Where a book's cover shows, which decides its size and whether it is worth moving.
enum BookCoverPlace {
    case row
    case card(BookLayoutKind)

    fileprivate var cornerRadius: CGFloat {
        switch self {
        case .row, .card(.gridDense): 6
        case .card: 10
        }
    }

    /// The densest grid draws its covers too small, and too many at once, for their movement to be seen.
    fileprivate var isWorthMoving: Bool {
        if case .card(.gridDense) = self { return false }
        return true
    }

    fileprivate var checkFont: Font {
        switch self {
        case .row, .card(.gridDense): .footnote
        case .card(.gridMedium): .body
        case .card: .title2
        }
    }
}

extension EnvironmentValues {
    /// The person's switch of the theme's sheet.
    @Entry var areCoverAnimationsEnabled = false
}

/// The book's upright cover, as wide as the space it gets, or its status icon where there is no cover to draw.
struct BookCover: View {
    let book: BookPresentationModel
    let cover: BookCoverPresentationModel
    let place: BookCoverPlace
    let strings: BooksText

    @Environment(\.areCoverAnimationsEnabled) private var areAnimationsEnabled

    var body: some View {
        CoverView(
            cover: CoverKey(book: book.id, kind: .book),
            share: Double(cover.readShare),
            playback: cover.isFinaleVisible ? .finished : .loop,
            isAnimated: areAnimationsEnabled && place.isWorthMoving
        ) {
            BookStatusIcon(book: book, strings: strings)
        }
        .aspectRatio(CoverKind.book.canvasSize, contentMode: .fit)
        .clipShape(RoundedRectangle(cornerRadius: place.cornerRadius, style: .continuous))
        .overlay(alignment: .bottomTrailing) {
            if cover.isCheckVisible {
                Image(systemName: "checkmark.circle.fill")
                    .symbolRenderingMode(.palette)
                    .foregroundStyle(.white, Color.accentColor)
                    .font(place.checkFont)
                    .padding(3)
                    .accessibilityHidden(true)
                    .transition(.scale.combined(with: .opacity))
            }
        }
        .animation(.spring(duration: 0.4), value: cover.isCheckVisible)
    }
}

/// Whether the book is read, where it has no cover.
struct BookStatusIcon: View {
    let book: BookPresentationModel
    let strings: BooksText

    var body: some View {
        Image(systemName: strings.statusSymbol(isCompleted: book.isCompleted))
            .foregroundStyle(Color.accentColor)
            .accessibilityHidden(true)
    }
}
