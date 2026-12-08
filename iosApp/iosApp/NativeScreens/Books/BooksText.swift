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
        groupTitles[NativeBookNames.shared.getGroupKey(group: group)] ?? ""
    }

    func testamentTitle(_ filter: BookTestamentFilter) -> String {
        guard let testament = filter.testament else { return text("testament_all") }
        return testamentTitles[testament.name] ?? ""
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

    // MARK: Sort and layout

    func sortTitle(_ order: BookSortKind) -> String {
        switch order {
        case .alphabeticalAscending: text("sort_alphabetical_ascending")
        case .alphabeticalDescending: text("sort_alphabetical_descending")
        }
    }

    func sortSymbol(_ order: BookSortKind) -> String {
        switch order {
        case .alphabeticalAscending: "arrow.up"
        case .alphabeticalDescending: "arrow.down"
        }
    }

    func layoutTitle(_ layout: BookLayoutKind) -> String {
        switch layout {
        case .list: text("layout_list")
        case .grid: text("layout_grid")
        }
    }

    func layoutSymbol(_ layout: BookLayoutKind) -> String {
        switch layout {
        case .list: "list.bullet"
        case .grid: "square.grid.2x2"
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
        var parts = [format("progress_accessibility", book.chapterProgressText, book.percentageText)]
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

    /// "Showing <name> · you typed “<typed>”", with the name in bold.
    func searchShowing(name: String, typed: String) -> AttributedString {
        var text = AttributedString(format("search_showing", name, typed))
        if let range = text.range(of: name) {
            text[range].font = .subheadline.bold()
        }
        return text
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
