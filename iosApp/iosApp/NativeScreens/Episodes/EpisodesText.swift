import Shared
import SwiftUI

/*
 * Kotlin enums reach Swift as classes, so these Swift enums mirror them by `name` to get exhaustive switches.
 */

enum ContinueEpisodeKindMirror: String {
    case continueEpisode = "CONTINUE"
    case start = "START"
    case listenAgain = "LISTEN_AGAIN"

    init(_ kind: ContinueEpisodeKind) {
        self = ContinueEpisodeKindMirror(rawValue: kind.name) ?? .continueEpisode
    }
}

enum EpisodeRowPlaybackKind: String {
    case idle = "NONE"
    case loading = "LOADING"
    case playing = "PLAYING"
    case paused = "PAUSED"

    init(_ playback: EpisodeRowPlayback) {
        self = EpisodeRowPlaybackKind(rawValue: playback.name) ?? .idle
    }
}

/// A row's download control, from the shared sealed `EpisodeRowDownload`.
enum EpisodeRowDownloadKind: Equatable {
    /// Where the platform keeps no downloads.
    case hidden
    case notDownloaded
    /// 0 until the audio's size is known.
    case downloading(percent: Int)
    case downloaded

    init(_ download: any EpisodeRowDownload) {
        switch download {
        case let downloading as EpisodeRowDownloadDownloading: self = .downloading(percent: Int(downloading.percent))
        case is EpisodeRowDownloadDownloaded: self = .downloaded
        case is EpisodeRowDownloadNotDownloaded: self = .notDownloaded
        default: self = .hidden
        }
    }
}

/// Maps the Episodes tab, a series and a book's series card to text in the in-app language.
/// Mirrors the shared EpisodeFilterType by `name`; a new filter stays out of the menu until it gets its text and
/// symbol here.
enum EpisodeFilterKind: String {
    case oldTestament = "OldTestament"
    case newTestament = "NewTestament"
    case notStarted = "NotStarted"
    case inProgress = "InProgress"
    case completed = "Completed"
    case downloaded = "Downloaded"

    init?(_ type: EpisodeFilterType) {
        self.init(rawValue: type.name)
    }
}

struct EpisodesText: Equatable, LocalizedStringTable {
    static let table = "Episodes"

    let localization: NativeLocalization
    /// Book group titles by `NativeBookNames.getGroupKey`, loaded from the shared Compose resources.
    var groupTitles: [String: String] = [:]

    func groupTitle(_ group: any BookGroup) -> String {
        BookGroupTitles.title(group, in: groupTitles)
    }

    /// "Continue · Ep. 3", "Start · Ep. 1" or "Listen again", the same words on every surface.
    func continueLabel(kind: ContinueEpisodeKind, episodeNumber: Int32) -> String {
        switch ContinueEpisodeKindMirror(kind) {
        case .continueEpisode: format("continue_episode", Int(episodeNumber))
        case .start: format("start_episode", Int(episodeNumber))
        case .listenAgain: text("listen_again")
        }
    }

    /// "3 / 12 completed · 25%", the progress of a series wherever it shows.
    func progress(listened: Int32, total: Int32, percent: Int32) -> String {
        format("progress", Int(listened), Int(total), Int(percent))
    }

    func filterTitle(_ filter: EpisodeFilterKind) -> String {
        switch filter {
        case .oldTestament: text("filter_old_testament")
        case .newTestament: text("filter_new_testament")
        case .notStarted: text("filter_not_started")
        case .inProgress: text("filter_in_progress")
        case .completed: text("filter_completed")
        case .downloaded: text("filter_downloaded")
        }
    }

    /// A group the shared EpisodeFilterGroup names, by `name`; one Kotlin adds later shows untitled until named here.
    func filterGroupTitle(_ group: EpisodeFilterGroup) -> String {
        switch group.name {
        case "Testament": text("filter_testament")
        case "Progress": text("filter_progress")
        case "Downloads": text("filter_downloads")
        default: ""
        }
    }

    func filterSymbol(_ filter: EpisodeFilterKind) -> String {
        switch filter {
        case .oldTestament: "scroll"
        case .newTestament: "book"
        case .notStarted: "circle"
        case .inProgress: "timelapse"
        case .completed: "checkmark.circle"
        case .downloaded: "arrow.down.circle"
        }
    }

    func episodesCount(_ count: Int32) -> String {
        format("episodes_count", Int(count))
    }

    func seriesEpisodes(_ count: Int32) -> String {
        format("series_episodes", Int(count))
    }

    func episodeNumber(_ number: Int32) -> String {
        format("episode_number", Int(number))
    }

    /// The server titles the parts in Portuguese only, so other languages name them by their episode range.
    func partTitle(_ title: any EpisodePartTitleModel) -> String {
        switch title {
        case let named as EpisodePartTitleModelNamed: named.title
        case let range as EpisodePartTitleModelRange:
            format("part_range", Int(range.firstEpisode), Int(range.lastEpisode))
        default: text("part_introduction")
        }
    }

    /// The chapters an episode covers and its length: "Chapters 1–3 · 18 min".
    func rowDetails(_ row: EpisodeRowUiModel) -> String {
        let duration = format("duration_minutes", Int(row.durationMinutes))
        guard let first = row.firstChapter?.intValue, let last = row.lastChapter?.intValue else { return duration }
        let chapters = first == last ? format("chapter", Int(first)) : format("chapters_range", Int(first), Int(last))
        return "\(chapters) · \(duration)"
    }

    /// What the tile and the trailing symbol show, for VoiceOver: whether the episode is Pro, heard or playing.
    func rowState(_ row: EpisodeRowUiModel) -> String {
        var states: [String] = []
        if row.isLocked { states.append(text("state_pro")) }
        if row.isFinished { states.append(text("state_listened")) }
        switch EpisodeRowPlaybackKind(row.playback) {
        case .playing: states.append(text("state_playing"))
        case .paused: states.append(text("state_paused"))
        case .idle, .loading: break
        }
        if EpisodeRowDownloadKind(row.download) == .downloaded { states.append(text("download_downloaded")) }
        return states.joined(separator: ", ")
    }

    /// The row's context menu offers the opposite of what the episode is: listened or not.
    func listenedToggleLabel(isFinished: Bool) -> String {
        text(isFinished ? "mark_not_listened" : "mark_listened")
    }

    /// "Genesis · Ep. 3", an episode a reference in the Episodes tab's search points at.
    func searchEpisodeCaption(_ episode: EpisodeSearchEpisodeUiModel) -> String {
        format("search_episode", episode.bookName, Int(episode.row.number))
    }

    /// "Genesis · Ep. 3", a download in the list of every series' downloads.
    func downloadTitle(_ item: EpisodeDownloadItemUiModel) -> String {
        format("downloads_item", item.bookName, Int(item.episodeNumber))
    }

    /// The download's language and what it takes: "English · 24 MB".
    func downloadDetails(_ item: EpisodeDownloadItemUiModel) -> String {
        format("downloads_item_details", languageName(item.language), fileSize(item.sizeBytes))
    }

    func downloadFailure(isNoStorage: Bool) -> String {
        text(isNoStorage ? "download_no_storage" : "download_failed")
    }

    func seriesCompletedMessage(episodeCount: Int) -> String {
        format("series_completed_message", episodeCount)
    }
}
