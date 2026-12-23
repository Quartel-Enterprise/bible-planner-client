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

    static func speed(_ speed: Float) -> String {
        let format = FloatingPointFormatStyle<Double>(locale: locale).precision(.fractionLength(1...2))
        return "\(Double(speed).formatted(format))×"
    }

    /// The last option is the end of what is playing, a chapter or an episode, which each player names.
    static func sleepTimer(_ option: Chapter_listeningListeningSleepTimerOption, end: String) -> String {
        switch option {
        case .fifteenMinutes: text("listening_timer_minutes", 15)
        case .thirtyMinutes: text("listening_timer_minutes", 30)
        case .endOfChapter: text(end)
        default: text("listening_timer_off")
        }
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
