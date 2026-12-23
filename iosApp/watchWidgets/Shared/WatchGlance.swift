import Foundation

/// What the widgets draw on one day, in the app's language. The app writes it, since the widgets have no database.
struct WatchGlance: Codable, Equatable {
    /// The reading the button marks.
    struct Reading: Codable, Equatable {
        let weekNumber: Int
        let dayNumber: Int
        let planType: String
    }

    /// The day as "2026-12-23", so a change of time zone moves it to the new midnight.
    let date: String
    let isConnected: Bool
    let kicker: String
    let headline: String
    let detail: String
    let badge: String?
    let streakDays: Int?
    let streakLabel: String?
    /// The watch face has no room for the kicker, so its lines say by themselves what they are about.
    let faceTitle: String
    let faceDetail: String
    /// The number of the day to read, or nil once today's reading is done.
    let dayText: String?
    let planProgress: Double
    let reading: Reading?
    let markAsReadLabel: String
}
