import Foundation

/// What the iPhone's and iPad's widget draws on one day, in the app's language.
struct TodayGlance: DatedGlance {
    /// The reading the button marks and a tap opens.
    struct Reading: Codable, Equatable {
        let weekNumber: Int
        let dayNumber: Int
        let planType: String
    }

    let date: String
    /// The theme picked in the app, which the system doesn't know: "LIGHT", "DARK" or "SYSTEM".
    let theme: String
    /// What the analytics call the state shown, nil before the app is first opened.
    let state: String?
    let kicker: String
    let kickerSymbol: String?
    let headline: String
    let detail: String
    /// Said beside the detail where there is room, as an overdue day is.
    let badge: String?
    let progress: Double
    let progressText: String
    /// The number of the day to read, or nil once today's reading is done.
    let dayText: String?
    let reading: Reading?
    let markAsReadLabel: String

    /// Carries what was shown, since the reading may have changed before the app opens.
    var url: URL? {
        guard let state else { return nil }
        var components = URLComponents()
        components.scheme = "bibleplanner"
        components.host = Self.urlHost
        components.queryItems = [URLQueryItem(name: "state", value: state)]
        if let reading {
            components.queryItems? += [
                URLQueryItem(name: "week", value: String(reading.weekNumber)),
                URLQueryItem(name: "day", value: String(reading.dayNumber)),
                URLQueryItem(name: "plan", value: reading.planType),
            ]
        }
        return components.url
    }

    static let urlHost = "today"
    static let widgetKind = "TodayReading"
}
