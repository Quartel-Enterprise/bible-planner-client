import SwiftUI
import WatchShared

/// The episode and its controls, with the options under them. The crown is the volume, as in every player of the watch.
struct WatchEpisodePlayerView: View {
    let state: WatchEpisodePlayerUiStatePlayer
    let onEvent: (any WatchEpisodePlayerUiEvent) -> Void

    var body: some View {
        // Read once: the screen is drawn again on every second of the episode.
        let bookName = WatchScreens.shared.getBookName(bookId: state.bookId)
        WatchPlayerPage(title: bookName, status: position) { _ in
            Text(state.title)
                .font(.headline)
            if state.isCaptionShown {
                // The height of two lines stays taken, so the controls don't move with each caption.
                Text(state.caption ?? "")
                    .font(.footnote)
                    .lineLimit(2, reservesSpace: true)
            }
            WatchPlaybackControls(
                isPlaying: state.isPlaying,
                back: .init(symbol: "gobackward.10", label: "episode_skip_backward") {
                    onEvent(WatchEpisodePlayerUiEventOnSkipBackwardClick.shared)
                },
                forward: .init(symbol: "goforward.10", label: "episode_skip_forward") {
                    onEvent(WatchEpisodePlayerUiEventOnSkipForwardClick.shared)
                },
                onPlayPause: { onEvent(WatchEpisodePlayerUiEventOnPlayPauseClick.shared) }
            )
            Text("\(time(state.positionSeconds)) · \(time(state.durationSeconds))")
                .font(.caption2)
                .monospacedDigit()
                .foregroundStyle(.secondary)
                .frame(maxWidth: .infinity)
        } options: {
            options(bookName: bookName)
        }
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
