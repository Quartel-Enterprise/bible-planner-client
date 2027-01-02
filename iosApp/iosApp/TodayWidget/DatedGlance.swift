import Foundation

/// What a widget draws on one day. The app writes it, since no widget has the database.
protocol DatedGlance: Codable, Equatable {
    /// The day as "2026-12-23", so a change of time zone moves it to the new midnight.
    var date: String { get }
}

extension DatedGlance {
    /// What to draw now and at each midnight ahead. Never empty: the day under way comes first, or the last one left, when
    /// the app hasn't run for longer than that.
    static func timeline(of glances: [Self], beforeFirstOpen: Self) -> [(date: Date, glance: Self)] {
        let now = Date.now
        let entries = glances.compactMap { glance in
            startOfDay(of: glance.date).map { (date: $0, glance: glance) }
        }
        let current = entries.last { $0.date <= now }?.glance ?? entries.first?.glance ?? beforeFirstOpen
        return [(date: now, glance: current)] + entries.filter { $0.date > now }
    }

    private static func startOfDay(of isoDate: String) -> Date? {
        let parts = isoDate.split(separator: "-").compactMap { Int($0) }
        guard parts.count == 3 else { return nil }
        let calendar = Calendar(identifier: .gregorian)
        return calendar.date(from: DateComponents(year: parts[0], month: parts[1], day: parts[2]))
    }
}
