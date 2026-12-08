import Shared
import SwiftUI

/*
 * Kotlin enums reach Swift as classes, so these Swift enums mirror them by `name` to get exhaustive switches.
 */

enum EpisodePlayerStatusKind: String {
    case loading = "LOADING"
    case playing = "PLAYING"
    case paused = "PAUSED"
    case ended = "ENDED"
    case failed = "FAILED"

    init(_ status: EpisodePlayerStatus) {
        self = EpisodePlayerStatusKind(rawValue: status.name) ?? .paused
    }
}

enum EpisodePlayerModeKind: String, CaseIterable {
    case video = "VIDEO"
    case podcast = "PODCAST"

    init(_ mode: EpisodePlayerMode) {
        self = EpisodePlayerModeKind(rawValue: mode.name) ?? .video
    }

    var mode: EpisodePlayerMode {
        switch self {
        case .video: .video
        case .podcast: .podcast
        }
    }
}

enum EpisodePlayerSheetKind: String, Identifiable {
    case subtitles = "SUBTITLES"
    case audioLanguage = "AUDIO_LANGUAGE"
    case speed = "SPEED"
    case sleepTimer = "SLEEP_TIMER"

    init?(_ sheet: EpisodePlayerSheet?) {
        guard let sheet else { return nil }
        self.init(rawValue: sheet.name)
    }

    var id: String {
        rawValue
    }

    var sheet: EpisodePlayerSheet {
        switch self {
        case .subtitles: .subtitles
        case .audioLanguage: .audioLanguage
        case .speed: .speed
        case .sleepTimer: .sleepTimer
        }
    }
}

enum SceneMotionKind: String {
    case zoomIn = "ZOOM_IN"
    case zoomOut = "ZOOM_OUT"
    case pan = "PAN"

    init(_ motion: SceneMotionModel) {
        self = SceneMotionKind(rawValue: motion.name) ?? .zoomIn
    }
}

extension EpisodePlayerUiStateLoaded {
    var statusKind: EpisodePlayerStatusKind {
        EpisodePlayerStatusKind(status)
    }

    var modeKind: EpisodePlayerModeKind {
        EpisodePlayerModeKind(mode)
    }

    var positionSeconds: Double {
        NativeEpisodePlayer.shared.getPositionSeconds(state: self)
    }

    var durationSeconds: Double {
        NativeEpisodePlayer.shared.getDurationSeconds(state: self)
    }

    /// Loading before the first frame, a failure and the end of the episode cover the stage with a card of their own.
    var isShowingStatusOverlay: Bool {
        switch statusKind {
        case .failed, .ended: true
        case .loading: frame == nil
        case .playing, .paused: false
        }
    }
}

/// Maps the episode player's state to text in the in-app language.
struct EpisodePlayerText: Equatable, LocalizedStringTable {
    static let table = "EpisodePlayer"

    let localization: NativeLocalization

    /// "12:05", in whole minutes and seconds as the Android player shows them, past an hour too.
    func clock(_ seconds: Double) -> String {
        let total = Int(max(seconds, 0))
        return String(format: "%ld:%02ld", total / 60, total % 60)
    }

    func title(_ state: EpisodePlayerUiStateLoaded) -> String {
        format("title", state.bookName, Int(state.episodeNumber))
    }

    func episode(_ number: Int32) -> String {
        format("episode", Int(number))
    }

    /// "Genesis 1–2 · Episode 3 of 12", or only the episode for an introduction that covers no chapter.
    func headingDetails(_ state: EpisodePlayerUiStateLoaded) -> String {
        let episodeLabel = state.episodeCount.map { count in
            format("episode_of", Int(state.episodeNumber), Int(count.int32Value))
        } ?? episode(state.episodeNumber)
        let chapters = chapters(bookName: state.bookName, first: state.firstChapter, last: state.lastChapter)
        return [chapters, episodeLabel].compactMap { $0 }.joined(separator: " · ")
    }

    /// "Genesis 1–2 · 18 min", what the next episode covers.
    func nextDetails(_ next: EpisodeNextUiModel, bookName: String) -> String {
        let chapters = chapters(bookName: bookName, first: next.firstChapter, last: next.lastChapter)
        return [chapters, format("duration_minutes", Int(next.durationMinutes))].compactMap { $0 }
            .joined(separator: " · ")
    }

    /// "Genesis 1–2", or "Genesis 1" for an episode of one chapter; nil for one that covers none.
    func chapters(bookName: String, first: KotlinInt?, last: KotlinInt?) -> String? {
        guard let first = first?.intValue, let last = last?.intValue else { return nil }
        if first == last {
            return format("chapter", bookName, first)
        }
        return format("chapters", bookName, first, last)
    }

    /// "1.25×", with the decimal separator of the app's language.
    func speed(_ speed: Float) -> String {
        format("speed_value", Double(speed).formatted(.number.precision(.fractionLength(0...2)).locale(locale)))
    }

    func sleepTimerOption(_ option: ListeningSleepTimerOption) -> String {
        switch ListeningSleepTimerKind(option) {
        case .off: text("sleep_timer_off")
        case .fifteenMinutes: text("sleep_timer_fifteen")
        case .thirtyMinutes: text("sleep_timer_thirty")
        case .endOfChapter: text("sleep_timer_end_of_episode")
        }
    }

    func languageName(_ language: Language) -> String {
        PreferencesText(localization: localization).languageName(language)
    }

    /// What the next episode card over the ended stage says above its title.
    func nextKicker(_ next: EpisodeNextUiModel, countdownSeconds: KotlinInt?) -> String {
        if next.isLocked {
            return format("next_pro", Int(next.number))
        }
        if let countdownSeconds {
            return format("next_countdown", Int(next.number), Int(countdownSeconds.int32Value))
        }
        return episode(next.number)
    }
}
