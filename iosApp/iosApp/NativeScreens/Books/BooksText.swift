import Shared
import SwiftUI

/// Maps the books state to text and SF Symbols in the in-app language.
struct BooksText: Equatable, LocalizedStringTable {
    static let table = "Books"

    let localization: NativeLocalization
    /// Book group titles by `NativeBookNames.getGroupKey`, loaded from the shared Compose resources.
    let groupTitles: [String: String]
    /// Testament titles by `BookTestament` name, loaded from the shared Compose resources.
    let testamentTitles: [String: String]

    func groupTitle(_ group: any BookGroup) -> String {
        BookGroupTitles.title(group, in: groupTitles)
    }

    func testamentTitle(_ filter: BookTestamentFilter) -> String {
        guard let testament = filter.testament else { return text("testament_all") }
        return testamentTitles[testament.name] ?? ""
    }

    /// The bar has no room for a testament's whole name beside its buttons.
    func testamentShortTitle(_ filter: BookTestamentFilter) -> String {
        switch BookTestamentFilterKind(filter) {
        case .all: text("testament_all")
        case .oldTestament: text("testament_old_short")
        case .newTestament: text("testament_new_short")
        }
    }

    func testamentSymbol(_ filter: BookTestamentFilter) -> String {
        switch BookTestamentFilterKind(filter) {
        case .all: "books.vertical"
        case .oldTestament: "scroll"
        case .newTestament: "book"
        }
    }

    func booksCount(_ count: Int) -> String {
        format("books_count", count)
    }

    // MARK: Filters

    func filterTitle(_ filter: BookFilterKind) -> String {
        switch filter {
        case .onlyRead: text("filter_read")
        case .onlyUnread: text("filter_unread")
        case .favorites: text("filter_favorites")
        }
    }

    func filterSymbol(_ filter: BookFilterKind) -> String {
        switch filter {
        case .onlyRead: "checkmark.circle"
        case .onlyUnread: "circle"
        case .favorites: "heart"
        }
    }

    // MARK: Layout

    /// A narrow screen's grids have fixed columns, which their titles name; elsewhere the titles name the density.
    func layoutTitle(_ layout: BookLayoutKind, namesColumns: Bool) -> String {
        if layout == .list { return text("layout_list") }
        if namesColumns { return format("layout_grid_columns", layout.narrowGridColumns) }
        return switch layout {
        case .list, .grid: text("layout_grid_spacious")
        case .gridMedium: text("layout_grid_medium")
        case .gridDense: text("layout_grid_dense")
        }
    }

    func layoutSymbol(_ layout: BookLayoutKind) -> String {
        switch layout {
        case .list: "list.bullet"
        case .grid: "square.grid.2x2"
        case .gridMedium: "square.grid.3x3"
        case .gridDense: "square.grid.4x3.fill"
        }
    }

    // MARK: Books

    func favoriteActionTitle(isFavorite: Bool) -> String {
        isFavorite ? text("favorite_remove") : text("favorite_add")
    }

    func favoriteSymbol(isFavorite: Bool) -> String {
        isFavorite ? "heart.fill" : "heart"
    }

    /// The symbol of the action that toggles the favorite, which removes it when the book is already one.
    func favoriteActionSymbol(isFavorite: Bool) -> String {
        isFavorite ? "heart.slash" : "heart"
    }

    /// What VoiceOver reads after the book's name: its progress, and whether it's completed or a favorite.
    func progressAccessibilityValue(_ book: BookPresentationModel) -> String {
        // The text is "read / total": the total after the slash says whether the book has one chapter.
        let total = book.chapterProgressText.split(separator: "/").last?.trimmingCharacters(in: .whitespaces)
        let hasOneChapter = total == "1"
        let progressKey = hasOneChapter ? "progress_accessibility_one_chapter" : "progress_accessibility"
        var parts = [format(progressKey, book.chapterProgressText, book.percentageText)]
        if book.isCompleted {
            parts.append(text("completed"))
        }
        if book.isFavorite {
            parts.append(text("favorite"))
        }
        return parts.joined(separator: ", ")
    }

    func statusSymbol(isCompleted: Bool) -> String {
        isCompleted ? "checkmark.circle.fill" : "book.closed"
    }

    /// The book's name with the part that matches the state's `highlightQuery` (the corrected name when the search
    /// was corrected) in bold and the accent color, ignoring case and accents.
    func highlightedName(_ name: String, query: String) -> Text {
        guard !query.trimmingCharacters(in: .whitespaces).isEmpty,
              let range = name.range(of: query, options: [.caseInsensitive, .diacriticInsensitive])
        else { return Text(verbatim: name) }
        return Text(name[..<range.lowerBound])
            + Text(name[range]).bold().foregroundStyle(Color.accentColor)
            + Text(name[range.upperBound...])
    }
}
