import Foundation

/// The watch app's text, in the language the shared code gives the names of the Bible's books in.
enum WatchText {
    /// Read once: the watch's language only changes in its settings, and the system starts the app again after that.
    private static let localization = NativeLocalization.current()

    static var locale: Locale {
        localization.locale
    }

    static func text(_ key: String, _ arguments: any CVarArg...) -> String {
        String(
            format: localization.text(key, table: "Watch"),
            locale: localization.locale,
            arguments: arguments
        )
    }
}
