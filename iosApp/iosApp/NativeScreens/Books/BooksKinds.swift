import Shared

/*
 * Kotlin enums reach Swift as classes, so these Swift enums mirror them by `name` to get exhaustive switches.
 * A name Kotlin adds later is left out of the menus until it gets its own text and symbol here.
 */

enum BookFilterKind: String {
    case onlyRead = "OnlyRead"
    case onlyUnread = "OnlyUnread"
    case favorites = "Favorites"

    init?(_ type: BookFilterType) {
        self.init(rawValue: type.name)
    }
}

enum BookSortKind: String {
    case alphabeticalAscending = "AlphabeticalAscending"
    case alphabeticalDescending = "AlphabeticalDescending"

    init?(_ order: BookSortOrder) {
        self.init(rawValue: order.name)
    }
}

enum BookTestamentFilterKind: String {
    case all = "All"
    case oldTestament = "OldTestament"
    case newTestament = "NewTestament"

    init(_ filter: BookTestamentFilter) {
        self = BookTestamentFilterKind(rawValue: filter.name) ?? .all
    }
}

enum BookLayoutKind: String {
    case list = "List"
    case grid = "Grid"
    case gridMedium = "GridMedium"
    case gridDense = "GridDense"

    init(_ format: BookLayoutFormat) {
        self = BookLayoutKind(rawValue: format.name) ?? .list
    }

    /// The cards in a line while the books are narrow, as on an iPhone. The list has none.
    var narrowGridColumns: Int {
        switch self {
        case .list: 1
        case .grid: 2
        case .gridMedium: 3
        case .gridDense: 4
        }
    }

    /// The least width of a card where a wide screen fits as many as it can.
    var wideCardMinWidth: CGFloat {
        switch self {
        case .list, .grid: 150
        case .gridMedium: 120
        case .gridDense: 90
        }
    }
}

extension BookGroupPresentationModel {
    /// A stable identity for the group's section, which a book changing inside the group keeps.
    var groupKey: String {
        NativeBookNames.shared.getGroupKey(group: group)
    }
}
