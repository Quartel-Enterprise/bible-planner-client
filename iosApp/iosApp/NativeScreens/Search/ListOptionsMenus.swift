import Shared
import SwiftUI

/// Mirrors the shared NameSortOrder by `name`, for an exhaustive switch; a new order stays out of the menus until it
/// gets its text and symbol here.
enum NameSortKind: String {
    case alphabeticalAscending = "AlphabeticalAscending"
    case alphabeticalDescending = "AlphabeticalDescending"

    init?(_ order: NameSortOrder) {
        self.init(rawValue: order.name)
    }
}

extension SearchText {
    func sortTitle(_ order: NameSortKind) -> String {
        switch order {
        case .alphabeticalAscending: text("sort_alphabetical_ascending")
        case .alphabeticalDescending: text("sort_alphabetical_descending")
        }
    }

    func sortSymbol(_ order: NameSortKind) -> String {
        switch order {
        case .alphabeticalAscending: "arrow.up"
        case .alphabeticalDescending: "arrow.down"
        }
    }
}

/// The name orders under "Sort By", each a toggle: picking the selected order again clears it, back to the list's own
/// order, as the ViewModel decides.
struct NameSortSection: View {
    let strings: SearchText
    let selectedOrder: NameSortOrder?
    let onSelect: (NameSortOrder) -> Void

    var body: some View {
        Section(strings.text("sort_by")) {
            ForEach(NameSortOrder.entries, id: \.self) { order in
                if let kind = NameSortKind(order) {
                    Toggle(isOn: Binding(
                        get: { order == selectedOrder },
                        set: { _ in onSelect(order) }
                    )) {
                        Label(strings.sortTitle(kind), systemImage: strings.sortSymbol(kind))
                    }
                }
            }
        }
    }
}

/// The sort menu of a list whose only view option is its order, beside its search in the bar.
struct ListSortMenu: View {
    let strings: SearchText
    let selectedOrder: NameSortOrder?
    let onSelect: (NameSortOrder) -> Void

    var body: some View {
        Menu {
            NameSortSection(strings: strings, selectedOrder: selectedOrder, onSelect: onSelect)
        } label: {
            // Filled while an order is on, as the filter's symbol is while a filter is.
            Label(
                strings.text("sort"),
                systemImage: selectedOrder == nil ? "arrow.up.arrow.down" : "arrow.up.arrow.down.circle.fill"
            )
        }
    }
}

/// One titled run of a list's filter menu, each option a toggle with its symbol; the ViewModel keeps one option of a
/// run on where its kind excludes the others.
struct ListFilterSection<Option: Hashable>: View {
    let title: String?
    let options: [Option]
    let isSelected: (Option) -> Bool
    let label: (Option) -> Label<Text, Image>
    let onToggle: (Option) -> Void

    var body: some View {
        Section {
            ForEach(options, id: \.self) { option in
                Toggle(isOn: Binding(
                    get: { isSelected(option) },
                    set: { _ in onToggle(option) }
                )) {
                    label(option)
                }
            }
        } header: {
            if let title {
                Text(title)
            }
        }
    }
}
