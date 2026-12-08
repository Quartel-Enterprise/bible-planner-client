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

/// Maps the Episodes tab, a series and a book's series card to text in the in-app language.
struct EpisodesText: Equatable, LocalizedStringTable {
    static let table = "Episodes"

    let localization: NativeLocalization
    /// Book group titles by `NativeBookNames.getGroupKey`, loaded from the shared Compose resources.
    var groupTitles: [String: String] = [:]

    func groupTitle(_ group: any BookGroup) -> String {
        groupTitles[NativeBookNames.shared.getGroupKey(group: group)] ?? ""
    }

    /// "Continue · Ep. 3", "Start · Ep. 1" or "Listen again", the same words on every surface.
    func continueLabel(kind: ContinueEpisodeKind, episodeNumber: Int32) -> String {
        switch ContinueEpisodeKindMirror(kind) {
        case .continueEpisode: format("continue_episode", Int(episodeNumber))
        case .start: format("start_episode", Int(episodeNumber))
        case .listenAgain: text("listen_again")
        }
    }

    /// "3 / 12 listened · 25%", the progress of a series wherever it shows.
    func progress(listened: Int32, total: Int32, percent: Int32) -> String {
        format("progress", Int(listened), Int(total), Int(percent))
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
        return states.joined(separator: ", ")
    }
}
