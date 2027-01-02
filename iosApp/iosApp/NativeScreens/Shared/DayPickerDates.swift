import Shared
import SwiftUI

/// The ViewModel reads a picked date as the UTC midnight of that day, as Material's date picker gives it.
enum DayPickerDates {
    private static let utcCalendar: Calendar = {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "UTC") ?? .gmt
        return calendar
    }()

    /// Gregorian in the user's time zone: `Calendar.current` can be Buddhist or Japanese, whose year numbers would
    /// land on another date once read by a Gregorian calendar, and Kotlin's dates are always Gregorian.
    static let localCalendar: Calendar = {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = .autoupdatingCurrent
        return calendar
    }()

    /// The day a UTC midnight falls on, at noon in the user's time zone.
    static func localDate(utcMillis: Int64) -> Date {
        let utcDate = Date(timeIntervalSince1970: TimeInterval(utcMillis) / 1000)
        var components = utcCalendar.dateComponents([.year, .month, .day], from: utcDate)
        components.hour = 12
        return localCalendar.date(from: components) ?? utcDate
    }

    static func utcMillis(localDate: Date) -> Int64 {
        let components = localCalendar.dateComponents([.year, .month, .day], from: localDate)
        let utcMidnight = utcCalendar.date(from: components) ?? localDate
        return Int64((utcMidnight.timeIntervalSince1970 * 1000).rounded())
    }
}
