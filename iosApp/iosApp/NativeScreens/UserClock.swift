import Foundation

/// The time of day on the user's own clock.
enum UserClock {
    static func timeText(_ date: Date, locale: Locale) -> String {
        date.formatted(.dateTime.hour().minute().locale(self.locale(locale)))
    }

    /// The in-app language decides the words, but the user's clock setting decides between 12 and 24 hours, which a
    /// locale built from a language tag alone would ignore.
    static func locale(_ locale: Locale) -> Locale {
        let systemTimeFormat = DateFormatter.dateFormat(fromTemplate: "j", options: 0, locale: .autoupdatingCurrent) ?? ""
        var components = Locale.Components(locale: locale)
        // A 12-hour clock writes its hour as "h" or "K"; the day period may be "a", "b" or "B", or missing.
        let isTwelveHour = systemTimeFormat.contains("h") || systemTimeFormat.contains("K")
        components.hourCycle = isTwelveHour ? .oneToTwelve : .zeroToTwentyThree
        return Locale(components: components)
    }
}
