import SwiftUI
import WatchShared

/// The episode and its controls, with the options on a screen of their own.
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
        let position = WatchText.episodePosition(state)
        Group {
            if cover == .missing {
                textPage(bookName: bookName, position: position)
            } else {
                coverPage(bookName: bookName, position: position)
            }
        }
        .watchCover($cover, url: state.coverUrl)
    }

    /// The caption takes the title's place over the cover, as there is no room for both.
    private func coverPage(bookName: String, position: String) -> some View {
        let isCaptionShown = state.isCaptionShown && !isLuminanceReduced
        return WatchCoverPlayerPage(
            title: state.title,
            details: details(bookName: bookName, position: position),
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
            controls
        } options: { close in
            options(bookName: bookName, close: close)
        }
    }

    private func textPage(bookName: String, position: String) -> some View {
        WatchPlayerPage(
            title: state.title,
            details: details(bookName: bookName, position: position),
            status: position
        ) { _ in
            Text(state.title)
                .font(.headline)
            if state.isCaptionShown { caption }
            Spacer(minLength: 0)
            controls
        } options: { close in
            options(bookName: bookName, close: close)
        }
    }

    /// The height of two lines stays taken, so the controls don't move with each caption.
    private var caption: some View {
        Text(state.caption ?? "")
            .font(.footnote)
            .lineLimit(2, reservesSpace: true)
    }

    private var controls: some View {
        WatchPlaybackControls(
            isPlaying: state.isPlaying,
            progress: Double(state.progress),
            back: .init(symbol: "gobackward.10", label: "episode_skip_backward") {
                onEvent(WatchEpisodePlayerUiEventOnSkipBackwardClick.shared)
            },
            forward: .init(symbol: "goforward.10", label: "episode_skip_forward") {
                onEvent(WatchEpisodePlayerUiEventOnSkipForwardClick.shared)
            },
            onPlayPause: { onEvent(WatchEpisodePlayerUiEventOnPlayPauseClick.shared) }
        )
    }

    private var times: String {
        "\(time(state.positionSeconds)) · \(time(state.durationSeconds))"
    }

    private func details(bookName: String, position: String) -> [String] {
        ["\(bookName) · \(position)", times]
    }

    /// `close` is for what is shown elsewhere: the next episode in the player, and the passage over it.
    @ViewBuilder private func options(bookName: String, close: @escaping () -> Void) -> some View {
        if let next = state.nextEpisode {
            WatchValueButton(text: WatchText.text("player_next"), value: next.title) {
                close()
                onEvent(WatchEpisodePlayerUiEventOnNextClick.shared)
            }
        }
        WatchOutputRow(device: state.outputDevice) { onEvent(WatchEpisodePlayerUiEventOnOutputClick.shared) }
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
                close()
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
