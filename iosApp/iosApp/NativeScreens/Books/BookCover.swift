import Shared
import SwiftUI

/// Where a book's cover shows, which decides its size and whether it is worth moving.
enum BookCoverPlace {
    case row
    case card(BookLayoutKind)

    fileprivate var isRow: Bool {
        if case .row = self { return true }
        return false
    }

    fileprivate var iconFont: Font {
        switch self {
        case .row: .title3
        case .card(.gridDense): .body
        case .card: .title2
        }
    }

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

/// The book's upright cover, or its status icon where there is no cover to draw: the covers are off, or their files
/// aren't on the device yet.
struct BookPicture: View {
    let book: BookPresentationModel
    let place: BookCoverPlace
    let strings: BooksText
    /// Also read by the card, which lays its heart on the cover.
    @Binding var isCoverMissing: Bool

    @ScaledMetric(relativeTo: .title3) private var rowIconWidth: CGFloat = 28
    private let rowCoverWidth: CGFloat = 44
    @Environment(\.areCoverAnimationsEnabled) private var areAnimationsEnabled

    var body: some View {
        if let cover = book.cover, !isCoverMissing {
            coverView(cover)
                .aspectRatio(CoverKind.book.canvasSize, contentMode: .fit)
                .frame(width: place.isRow ? rowCoverWidth : nil)
                .clipShape(RoundedRectangle(cornerRadius: place.cornerRadius, style: .continuous))
                .overlay(alignment: .bottomTrailing) {
                    if cover.isCheckVisible { check }
                }
                .animation(.spring(duration: 0.4), value: cover.isCheckVisible)
        } else {
            Image(systemName: strings.statusSymbol(isCompleted: book.isCompleted))
                .foregroundStyle(Color.accentColor)
                .accessibilityHidden(true)
                .font(place.iconFont)
                .frame(width: place.isRow ? rowIconWidth : nil)
                .background {
                    // The files may come while the list shows.
                    if book.cover != nil {
                        CoverAwaiter(cover: key) { isCoverMissing = false }
                    }
                }
        }
    }

    private var key: CoverKey {
        CoverKey(book: book.id, kind: .book)
    }

    private func coverView(_ cover: BookCoverPresentationModel) -> some View {
        CoverView(
            cover: key,
            share: Double(cover.readShare),
            playback: cover.isFinaleVisible ? .finished : .loop,
            isAnimated: areAnimationsEnabled && place.isWorthMoving,
            onAvailable: { isAvailable in
                if isCoverMissing == isAvailable { isCoverMissing = !isAvailable }
            }
        )
    }

    private var check: some View {
        Image(systemName: "checkmark.circle.fill")
            .symbolRenderingMode(.palette)
            .foregroundStyle(.white, Color.accentColor)
            .font(place.checkFont)
            .padding(3)
            .accessibilityHidden(true)
            .transition(.scale.combined(with: .opacity))
    }
}
