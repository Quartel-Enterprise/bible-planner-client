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

/// The gear's sheet (SETTINGS), the ones its settings with a value open, and the list of the player's keys.
enum EpisodePlayerSheetKind: String, Identifiable {
    case settings = "SETTINGS"
    case audioLanguage = "AUDIO_LANGUAGE"
    case speed = "SPEED"
    case sleepTimer = "SLEEP_TIMER"
    case shortcuts = "SHORTCUTS"

    init?(_ sheet: EpisodePlayerSheet?) {
        guard let sheet else { return nil }
        self.init(rawValue: sheet.name)
    }

    var id: String {
        rawValue
    }

    var sheet: EpisodePlayerSheet {
        switch self {
        case .settings: .settings
        case .audioLanguage: .audioLanguage
        case .speed: .speed
        case .sleepTimer: .sleepTimer
        case .shortcuts: .shortcuts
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

    var positionSeconds: Double {
        NativeEpisodePlayer.shared.getPositionSeconds(state: self)
    }

    var durationSeconds: Double {
        NativeEpisodePlayer.shared.getDurationSeconds(state: self)
    }

    /// The symbol of what the theater mode's button does: the video alone across the page, or the two columns again.
    var theaterModeSymbol: String {
        isTheaterModeEnabled ? "rectangle.split.2x1" : "rectangle"
    }

    /// The name of what the theater mode's button does, a key of EpisodePlayer.strings.
    var theaterModeLabelKey: String {
        isTheaterModeEnabled ? "default_view" : "theater_mode"
    }

    /// Nothing to skip in while the episode loads or after it failed.
    var canSkip: Bool {
        statusKind != .failed && statusKind != .loading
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

    /// The shortcut's name in the list and in the app's menu.
    func shortcut(_ shortcut: EpisodePlayerShortcut) -> String {
        text("shortcut_\(shortcut.key)")
    }

    /// "12:05", in whole minutes and seconds as the Android player shows them, past an hour too.
    func clock(_ seconds: Double) -> String {
        let total = Int(max(seconds, 0))
        return String(format: "%ld:%02ld", total / 60, total % 60)
    }

    func title(_ state: EpisodePlayerUiStateLoaded) -> String {
        isIntroduction(state.episodeNumber)
            ? format("introduction_title", state.bookName)
            : format("title", state.bookName, Int(state.episodeNumber))
    }

    /// "Episode 3", or "Introduction" for the one before the first.
    func episode(_ number: Int32) -> String {
        isIntroduction(number) ? text("introduction") : format("episode", Int(number))
    }

    /// "Genesis 1–2 · Episode 3 of 12", or only the episode for an introduction that covers no chapter.
    func headingDetails(_ state: EpisodePlayerUiStateLoaded) -> String {
        let chapters = chapters(bookName: state.bookName, first: state.firstChapter, last: state.lastChapter)
        return [chapters, episodeLabel(state)].compactMap { $0 }.joined(separator: " · ")
    }

    /// "Genesis 1–2 · Episode 1 of 16 · 14 min", under the title of the watch page. The length is the audio's, rounded
    /// up, once it is known, the series' until then, and left out while neither knows it.
    func watchDetails(_ state: EpisodePlayerUiStateLoaded) -> String {
        let seriesMinutes = state.episodes.first { $0.number == state.episodeNumber }.map { Int($0.durationMinutes) }
        let minutes = state.durationSeconds > 0 ? Int((state.durationSeconds / 60).rounded(.up)) : seriesMinutes
        return [headingDetails(state), minutes.map { format("duration_minutes", $0) }].compactMap { $0 }
            .joined(separator: " · ")
    }

    /// "Genesis · Episode 1 of 16", under the title over a full screen stage.
    func fullScreenSubtitle(_ state: EpisodePlayerUiStateLoaded) -> String {
        format("full_screen_subtitle", state.bookName, episodeLabel(state))
    }

    /// "Episode 3 of 12", or only the episode until the series' length is known.
    private func episodeLabel(_ state: EpisodePlayerUiStateLoaded) -> String {
        if isIntroduction(state.episodeNumber) { return episode(state.episodeNumber) }
        return state.episodeCount.map { count in
            format("episode_of", Int(state.episodeNumber), Int(count.int32Value))
        } ?? episode(state.episodeNumber)
    }

    /// "3. The fall"; the row of an introduction says what it is under its title, where the others say their chapters.
    func rowTitle(_ row: EpisodeRowUiModel) -> String {
        isIntroduction(row.number) ? row.title : format("row_title", Int(row.number), row.title)
    }

    /// "Genesis 3–5 · 15 min", where an episode of the series list sits in the book and how long it is, or
    /// "Introduction · 4 min".
    ///
    /// Why: a long book's line wraps in a narrow row, and the system would also break it after the dash of "3–5" or
    /// inside "15 min". A word joiner and no-break spaces keep each of them whole.
    func rowDetails(_ row: EpisodeRowUiModel, bookName: String) -> String {
        let duration = format("duration_minutes", Int(row.durationMinutes))
        let wholePassage = rowPassage(row, bookName: bookName).replacingOccurrences(of: "–", with: "–\u{2060}")
        let wholeDuration = duration.replacingOccurrences(of: " ", with: "\u{00A0}")
        return "\(wholePassage)\u{00A0}· \(wholeDuration)"
    }

    /// "Genesis 1–2", where an episode of the series list sits in the book; an introduction says it is one.
    private func rowPassage(_ row: EpisodeRowUiModel, bookName: String) -> String {
        if isIntroduction(row.number) { return text("introduction") }
        return chapters(bookName: bookName, first: row.firstChapter, last: row.lastChapter) ?? text("introduction")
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
        format("speed_value", listeningSpeedNumber(speed, locale: locale))
    }

    /// "1,00" on top of the speed panel and "1,0" on its suggestions, up to two decimals in the app's language.
    func speedNumber(_ speed: Float, minimumFractionDigits: Int) -> String {
        listeningSpeedNumber(speed, locale: locale, minimumFractionDigits: minimumFractionDigits)
    }

    func sleepTimerOption(_ option: ListeningSleepTimerOption) -> String {
        switch ListeningSleepTimerKind(option) {
        case .off: text("sleep_timer_off")
        case .fifteenMinutes: text("sleep_timer_fifteen")
        case .thirtyMinutes: text("sleep_timer_thirty")
        case .endOfChapter: text("sleep_timer_end_of_episode")
        }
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
