import Shared
import SwiftUI

/// An hour of the day, between the shared state and the system's time picker.
struct ReadingReminderTime: Equatable {
    let hour: Int
    let minute: Int

    init(_ time: Kotlinx_datetimeLocalTime) {
        hour = Int(time.hour)
        minute = Int(time.minute)
    }

    init(date: Date) {
        let components = Calendar.current.dateComponents([.hour, .minute], from: date)
        hour = components.hour ?? 0
        minute = components.minute ?? 0
    }

    /// The hour on a day with no daylight saving change that could skip it, since only the hour matters.
    var date: Date {
        let components = DateComponents(year: 2026, month: 1, day: 15, hour: hour, minute: minute)
        return Calendar(identifier: .gregorian).date(from: components) ?? Date()
    }

    func text(locale: Locale) -> String {
        UserClock.timeText(date, locale: locale)
    }
}
