import Shared

/// One lookup from a book group to its title and section key, shared by the Books and Episodes lists.
enum BookGroupTitles {
    static func key(_ group: any BookGroup) -> String {
        NativeBookNames.shared.getGroupKey(group: group)
    }

    static func title(_ group: any BookGroup, in titles: [String: String]) -> String {
        titles[key(group)] ?? ""
    }
}
