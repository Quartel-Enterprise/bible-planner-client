import Foundation
import Shared

/// A screen's string table read in the in-app language, so each screen's text type only names its table.
protocol LocalizedStringTable {
    static var table: String { get }
    var localization: NativeLocalization { get }
}

extension LocalizedStringTable {
    var locale: Locale { localization.locale }

    func text(_ key: String) -> String {
        localization.text(key, table: Self.table)
    }

    /// Formats a string or a `.stringsdict` plural; integers go in as `Int` for the `%ld` specifiers.
    func format(_ key: String, _ arguments: CVarArg...) -> String {
        String(format: text(key), locale: locale, arguments: arguments)
    }

    /// A language's name in the in-app language, as the profile names it.
    func languageName(_ language: Language) -> String {
        PreferencesText(localization: localization).languageName(language)
    }

    /// A file size in the user's locale, such as "8.2 MB".
    func fileSize(_ bytes: Int64) -> String {
        bytes.formatted(.byteCount(style: .file).locale(locale))
    }
}
