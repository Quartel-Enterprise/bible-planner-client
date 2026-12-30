import SwiftUI
import WatchShared

/// The episode and its controls, with the options under them. The crown is the volume, as in every player of the watch.
struct WatchEpisodePlayerView: View {
    let state: WatchEpisodePlayerUiStatePlayer
    let onEvent: (any WatchEpisodePlayerUiEvent) -> Void

    @State private var cover: WatchCover
    @Environment(\.isLuminanceReduced) private var isLuminanceReduced

    init(state: WatchEpisodePlayerUiStatePlayer, onEvent: @escaping (any WatchEpisodePlayerUiEvent) -> Void) {
        self.state = state
        self.onEvent = onEvent
        _cover = State(initialValue: .initial(url: state.coverUrl))
    }

    var body: some View {
        // Read once: the screen is drawn again on every second of the episode.
        let bookName = WatchScreens.shared.getBookName(bookId: state.bookId)
        Group {
            if cover == .missing {
                textPage(bookName: bookName)
            } else {
                coverPage(bookName: bookName)
            }
        }
        .watchCover($cover, url: state.coverUrl)
    }

    /// The caption takes the title's place over the cover, as there is no room for both.
    private func coverPage(bookName: String) -> some View {
        let isCaptionShown = state.isCaptionShown && !isLuminanceReduced
        return WatchCoverPlayerPage(
            title: bookName,
            time: times,
            cover: cover,
            coverOpacity: isCaptionShown ? 0.55 : 1
        ) {
            VStack(spacing: 0) {
                if isCaptionShown {
                    caption
                } else {
                    Text(state.title)
                        .font(.headline)
                        .lineLimit(2)
                    Text(position)
                        .font(.caption2)
                        .foregroundStyle(.secondary)
                }
            }
            .multilineTextAlignment(.center)
            .padding(.horizontal, 8)
            controls(progress: progress)
        } options: {
            options(bookName: bookName)
        }
    }

    private func textPage(bookName: String) -> some View {
        WatchPlayerPage(title: bookName, status: position) { _ in
            Text(state.title)
                .font(.headline)
            if state.isCaptionShown { caption }
            controls(progress: nil)
            Text(times)
                .font(.caption2)
                .monospacedDigit()
                .foregroundStyle(.secondary)
                .frame(maxWidth: .infinity)
        } options: {
            options(bookName: bookName)
        }
    }

    /// The height of two lines stays taken, so the controls don't move with each caption.
    private var caption: some View {
        Text(state.caption ?? "")
            .font(.footnote)
            .lineLimit(2, reservesSpace: true)
    }

    private func controls(progress: Double?) -> some View {
        WatchPlaybackControls(
            isPlaying: state.isPlaying,
            progress: progress,
            back: .init(symbol: "gobackward.10", label: "episode_skip_backward") {
                onEvent(WatchEpisodePlayerUiEventOnSkipBackwardClick.shared)
            },
            forward: .init(symbol: "goforward.10", label: "episode_skip_forward") {
                onEvent(WatchEpisodePlayerUiEventOnSkipForwardClick.shared)
            },
            onPlayPause: { onEvent(WatchEpisodePlayerUiEventOnPlayPauseClick.shared) }
        )
    }

    private var progress: Double {
        guard state.durationSeconds > 0 else { return 0 }
        return min(max(Double(state.positionSeconds) / Double(state.durationSeconds), 0), 1)
    }

    private var times: String {
        "\(time(state.positionSeconds)) · \(time(state.durationSeconds))"
    }

    /// An episode already playing, opened without a connection, doesn't know how many there are.
    private var position: String {
        let number = Int(state.episodeNumber)
        return state.episodeCount.map { WatchText.text("episode_position", number, $0.intValue) }
            ?? WatchText.text("episode_number", number)
    }

    @ViewBuilder private func options(bookName: String) -> some View {
        WatchValueButton(text: WatchText.text("listening_speed"), value: WatchText.speed(state.speed)) {
            onEvent(WatchEpisodePlayerUiEventOnSpeedClick.shared)
        }
        WatchValueButton(text: WatchText.text("listening_sleep_timer"), value: sleepTimer) {
            onEvent(WatchEpisodePlayerUiEventOnSleepTimerClick.shared)
        }
        WatchToggleRow(
            text: WatchText.text("episode_show_caption"),
            isOn: state.isCaptionShown,
            onToggle: { onEvent(WatchEpisodePlayerUiEventOnCaptionToggle(isEnabled: $0)) }
        )
        Button(WatchText.text(state.isCompleted ? "episode_mark_not_completed" : "episode_mark_completed")) {
            onEvent(WatchEpisodePlayerUiEventOnCompletedToggle.shared)
        }
        .buttonBorderShape(.roundedRectangle)
        if let chapterNumber = state.chapterNumber?.intValue {
            Button(WatchText.text("episode_read_chapter", bookName, chapterNumber)) {
                onEvent(WatchEpisodePlayerUiEventOnReadChapterClick.shared)
            }
            .buttonBorderShape(.roundedRectangle)
        }
        WatchAiVoicesNote()
    }

    private var sleepTimer: String {
        WatchText.sleepTimer(state.sleepTimer, end: "episode_timer_end")
    }

    private func time(_ seconds: Int64) -> String {
        Duration.seconds(seconds).formatted(.time(pattern: .minuteSecond))
    }
}
