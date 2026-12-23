import Foundation
import WatchShared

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

    static func kicker(of mode: PlanMode) -> String {
        switch mode {
        case .theNew: text("kicker_new")
        case .behind: text("kicker_behind")
        case .caughtup: text("kicker_caught_up")
        case .ahead: text("kicker_ahead")
        default: text("kicker_today")
        }
    }
}
