import Foundation

/// The text of the downloads' Live Activities, in the in-app language.
struct DownloadActivityText: LocalizedStringTable {
    static let table = "DownloadActivity"

    let localization: NativeLocalization

    static func current() -> DownloadActivityText {
        DownloadActivityText(localization: NativeLocalization.current())
    }

    func state(_ state: DownloadActivityPhase) -> String {
        switch state {
        case .downloading: text("downloading")
        case .paused: text("paused")
        case .complete: text("complete")
        case .failed: text("failed")
        }
    }

    /// The same format as the reading plan's progress, e.g. "67.25%", or "67,25 %" in Spanish.
    func percent(_ progress: Double) -> String {
        progress.formatted(.percent.precision(.fractionLength(0...2)).locale(locale))
    }

    func progress(_ percentLabel: String) -> String {
        format("progress", percentLabel)
    }

    func timeLeft(_ seconds: Double) -> String {
        // Rounded up, so the last second doesn't read as none left.
        let wholeSeconds = max(1, Int(seconds.rounded(.up)))
        return wholeSeconds < 60
            ? format("seconds_left", wholeSeconds)
            : format("minutes_left", wholeSeconds / 60)
    }
}
