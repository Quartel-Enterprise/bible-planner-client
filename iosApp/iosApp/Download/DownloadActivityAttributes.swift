import ActivityKit
import Foundation

// MARK: - Attributes
// This file belongs to BOTH the main app target AND the BibleDownloadWidget extension target, through the
// extension's membership exceptions in the Xcode project.

/// What every kind of download tells its Live Activity.
///
/// Each kind keeps a type of its own, whose name the system finds the Live Activities of an earlier launch by, so
/// don't rename them: one left up by an older build would stay on the Lock Screen with nobody to end it.
protocol DownloadActivityAttributes: ActivityAttributes where ContentState == DownloadActivityState {
    static var kind: DownloadKind { get }
    /// Names the download, and only it, among those of its kind.
    var downloadId: String { get }
}

struct BibleDownloadAttributes: DownloadActivityAttributes {
    typealias ContentState = DownloadActivityState

    static let kind = DownloadKind.bible

    /// Stable identifier for the Bible version (e.g. "nvi")
    let versionId: String
    /// Display name shown in the Live Activity (e.g. "NVI")
    let versionName: String

    var downloadId: String { versionId }
}

struct EpisodeDownloadAttributes: DownloadActivityAttributes {
    typealias ContentState = DownloadActivityState

    static let kind = DownloadKind.episode

    let downloadId: String
    /// The book's `BookId` name, which the app names it in its language by.
    let bookId: String
    let episodeNumber: Int
    /// In the episode's own language; nil when the app doesn't know it.
    let title: String?
}

// MARK: - State

struct DownloadActivityState: Codable, Hashable {
    /// Download progress from 0.0 to 1.0
    var progress: Double
    /// Formatted string, e.g. "67" or "67.25"
    var progressStr: String
    var downloadState: DownloadActivityPhase
    /// Optional label shown on lock screen, e.g. "Est. 45s left"
    var estimatedTimeLabel: String?
    /// The state in the in-app language, e.g. "Paused". The widget can't read the app's language, so the app
    /// sends the text; nil in a state an older build of the app left behind.
    var stateLabel: String?
    /// The progress in the in-app language, e.g. "67% complete"; nil as `stateLabel`.
    var progressLabel: String?
    /// The percentage as the in-app language writes it, e.g. "67.25%" or "67,25 %"; nil as `stateLabel`.
    var percentLabel: String?
    /// What downloads, in the in-app language, e.g. "Genesis · Ep. 3"; nil for one whose attributes name it.
    var nameLabel: String?
}

enum DownloadActivityPhase: String, Codable, Hashable {
    case downloading
    case paused
    case complete
    case failed

    /// Whether the download may still go on, and so be cancelled.
    var isUnfinished: Bool { self == .downloading || self == .paused }
}
