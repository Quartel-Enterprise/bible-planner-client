import Shared
import SwiftUI

/// A book in the list layout: its status, name, chapter progress, and a favorite button.
struct BookRow: View {
    let book: BookPresentationModel
    let searchQuery: String
    let strings: BooksText
    /// Whether the book is open beside the list on a wide window.
    var isOpen = false
    let onEvent: (BooksUiEvent) -> Void

    @ScaledMetric(relativeTo: .title3) private var statusColumnWidth: CGFloat = 28
    private let coverWidth: CGFloat = 44

    var body: some View {
        HStack(spacing: 12) {
            Button {
                onEvent(BooksUiEventOnBookClick(book: book))
            } label: {
                HStack(spacing: 12) {
                    if let cover = book.cover {
                        BookCover(book: book, cover: cover, place: .row, strings: strings)
                            .frame(width: coverWidth)
                    } else {
                        BookStatusIcon(book: book, strings: strings)
                            .font(.title3)
                            .frame(width: statusColumnWidth)
                    }
                    VStack(alignment: .leading, spacing: 6) {
                        strings.highlightedName(book.name, query: searchQuery)
                            .font(.headline)
                        BookProgress(book: book)
                    }
                    Image(systemName: "chevron.forward")
                        .font(.footnote.weight(.semibold))
                        .foregroundStyle(.tertiary)
                        .accessibilityHidden(true)
                }
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(book.name)
            .accessibilityValue(strings.progressAccessibilityValue(book))
            .accessibilityAddTraits(isOpen ? [.isButton, .isSelected] : .isButton)
            .accessibilityAction { onEvent(BooksUiEventOnBookClick(book: book)) }
            BookFavoriteButton(book: book, strings: strings, onEvent: onEvent)
                .font(.title3)
        }
        .swipeActions(edge: .trailing) {
            Button {
                onEvent(BooksUiEventOnToggleFavorite(bookId: book.id))
            } label: {
                Label(
                    strings.favoriteActionTitle(isFavorite: book.isFavorite),
                    systemImage: strings.favoriteActionSymbol(isFavorite: book.isFavorite)
                )
            }
            .tint(.accentColor)
        }
    }
}

/// A group's books in two cards side by side, the first half in the leading one.
struct BookColumns: View {
    let books: [BookPresentationModel]
    let searchQuery: String
    let strings: BooksText
    /// The two sides of an open iPhone Duo's fold, nil where none runs between the cards.
    let foldColumns: FoldColumns?
    let onEvent: (BooksUiEvent) -> Void

    var body: some View {
        let leadingCount = (books.count + 1) / 2
        HStack(alignment: .top, spacing: foldColumns?.gap ?? 16) {
            card(Array(books.prefix(leadingCount)))
                .leadingColumn(foldColumns)
            if books.count > 1 {
                card(Array(books.dropFirst(leadingCount)))
            } else {
                Color.clear
                    .frame(maxWidth: .infinity, maxHeight: 0)
            }
        }
    }

    private func card(_ books: [BookPresentationModel]) -> some View {
        VStack(spacing: 0) {
            ForEach(books, id: \.id) { book in
                BookRow(book: book, searchQuery: searchQuery, strings: strings, onEvent: onEvent)
                    .padding(.horizontal, 16)
                    .padding(.vertical, 10)
                    // On the row, so the menu's lifted preview is the row on its card and the padding takes the press.
                    .background(GroupedCard.rowBackground)
                    .contentShape(Rectangle())
                    // A list row offers the favorite on a swipe; outside a list it is the row's menu.
                    .contextMenu {
                        BookFavoriteMenuButton(book: book, strings: strings, onEvent: onEvent)
                    }
                if book.id != books.last?.id {
                    Divider()
                        .padding(.leading, 16)
                }
            }
        }
        .frame(maxWidth: .infinity)
        .background(GroupedCard.background)
        .clipShape(RoundedRectangle(cornerRadius: GroupedCard.cornerRadius, style: .continuous))
    }
}

/// A book in the grid layout: a card with its status, name and chapter progress, and a favorite button. The denser
/// the grid, the tighter the card; the densest one has no room for the chapter count.
struct BookCard: View {
    let book: BookPresentationModel
    let density: BookLayoutKind
    let searchQuery: String
    let strings: BooksText
    /// Whether the book is open beside the list on a wide window.
    var isOpen = false
    let onEvent: (BooksUiEvent) -> Void

    private var isCompact: Bool { density == .gridDense }

    private var contentPadding: CGFloat {
        switch density {
        case .list, .grid: 16
        case .gridMedium: 10
        case .gridDense: 8
        }
    }

    private var nameFont: Font {
        switch density {
        case .list, .grid: .headline
        case .gridMedium: .subheadline.weight(.semibold)
        case .gridDense: .caption.weight(.semibold)
        }
    }

    var body: some View {
        Button {
            onEvent(BooksUiEventOnBookClick(book: book))
        } label: {
            VStack(alignment: .leading, spacing: isCompact ? 6 : 10) {
                if let cover = book.cover {
                    BookCover(book: book, cover: cover, place: .card(density), strings: strings)
                } else {
                    BookStatusIcon(book: book, strings: strings)
                        .font(isCompact ? .body : .title2)
                }
                strings.highlightedName(book.name, query: searchQuery)
                    .font(nameFont)
                    .lineLimit(isCompact ? 1 : 2, reservesSpace: true)
                    // Why: a long one-word name ("Tessalonicenses") can't wrap, so it shrinks instead of truncating.
                    .minimumScaleFactor(0.75)
                    .multilineTextAlignment(.leading)
                BookProgress(book: book, density: density)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(contentPadding)
            .background(
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .fill(isOpen ? GroupedCard.selectedRowBackground : Color(uiColor: .secondarySystemGroupedBackground))
            )
            .contentShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(book.name)
        .accessibilityValue(strings.progressAccessibilityValue(book))
        .accessibilityAddTraits(isOpen ? [.isButton, .isSelected] : .isButton)
        // Why: ignoring the children drops the button's own press, which VoiceOver on the Mac needs to open the book.
        .accessibilityAction { onEvent(BooksUiEventOnBookClick(book: book)) }
        .accessibilityAction(named: Text(strings.favoriteActionTitle(isFavorite: book.isFavorite))) {
            onEvent(BooksUiEventOnToggleFavorite(bookId: book.id))
        }
        // Outside the card's button, so a tap on the heart doesn't open the book too.
        .overlay(alignment: .topTrailing) {
            BookFavoriteButton(book: book, strings: strings, onEvent: onEvent)
                .font(isCompact ? .body : .title3)
                .background {
                    // The heart lies on the cover then, whose colors it can't be told from.
                    if book.cover != nil {
                        Circle()
                            .fill(Color(uiColor: .systemBackground).opacity(0.85))
                            .padding(-5)
                    }
                }
                .padding(book.cover == nil ? min(contentPadding, 12) : contentPadding + 9)
        }
        .contextMenu {
            BookFavoriteMenuButton(book: book, strings: strings, onEvent: onEvent)
        }
    }
}

/// The favorite toggle in a book's context menu.
private struct BookFavoriteMenuButton: View {
    let book: BookPresentationModel
    let strings: BooksText
    let onEvent: (BooksUiEvent) -> Void

    var body: some View {
        Button {
            onEvent(BooksUiEventOnToggleFavorite(bookId: book.id))
        } label: {
            Label(
                strings.favoriteActionTitle(isFavorite: book.isFavorite),
                systemImage: strings.favoriteActionSymbol(isFavorite: book.isFavorite)
            )
        }
    }
}

/// The chapters read, the percentage and a bar, as the shared screen shows them.
private struct BookProgress: View {
    let book: BookPresentationModel
    /// The grid card's density; a row of the list reads as the roomiest one.
    var density = BookLayoutKind.grid

    /// The percentage alone, on the densest card.
    private var isCompact: Bool { density == .gridDense }
    /// A smaller line, so "150 / 150" and its percentage fit a narrow card.
    private var isTight: Bool { density == .gridMedium || density == .gridDense }

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            ProgressView(value: Double(book.progress))
                .tint(.accentColor)
            HStack {
                if !isCompact {
                    Text(book.chapterProgressText)
                    Spacer(minLength: isTight ? 4 : 8)
                }
                Text(book.percentageText)
            }
            .font((isTight ? Font.caption2 : Font.footnote).monospacedDigit())
            .lineLimit(1)
            .minimumScaleFactor(0.8)
            .foregroundStyle(.secondary)
        }
    }
}

private struct BookFavoriteButton: View {
    let book: BookPresentationModel
    let strings: BooksText
    let onEvent: (BooksUiEvent) -> Void

    var body: some View {
        Button {
            onEvent(BooksUiEventOnToggleFavorite(bookId: book.id))
        } label: {
            Image(systemName: strings.favoriteSymbol(isFavorite: book.isFavorite))
                .foregroundStyle(book.isFavorite ? Color.accentColor : Color.secondary)
                .contentTransition(.symbolEffect(.replace))
        }
        .buttonStyle(.borderless)
        .accessibilityLabel(strings.text("favorite"))
        .accessibilityAddTraits(book.isFavorite ? [.isSelected] : [])
    }
}
