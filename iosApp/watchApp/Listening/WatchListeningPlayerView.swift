import SwiftUI
import WatchShared

/// The verse being read and its controls.
struct WatchListeningPlayerView: View {
    let state: WatchListeningUiStatePlayer
    let onEvent: (any WatchListeningUiEvent) -> Void

    var body: some View {
        WatchPlayerPage(
            title: state.title,
            details: [WatchText.text("listening_remaining_minutes", Int(state.remainingMinutes))],
            status: WatchText.text(
                "listening_position",
                state.title,
                Int(state.verseNumber),
                Int(state.lastVerseNumber)
            )
        ) { onScrollEnd in
            WatchReadVerseText(
                text: state.verseText,
                readRange: state.readRange.map { NSRange(location: Int($0.first), length: Int($0.last - $0.first) + 1) },
                isWordHighlighted: state.settings.isWordHighlightEnabled,
                onScrollEnd: onScrollEnd
            )
            Spacer(minLength: 0)
            WatchPlaybackControls(
                isPlaying: state.isPlaying,
                progress: Double(state.progress),
                back: .init(symbol: "backward.end.fill", label: "listening_previous_verse") {
                    onEvent(WatchListeningUiEventOnPreviousVerseClick.shared)
                },
                forward: .init(symbol: "forward.end.fill", label: "listening_next_verse") {
                    onEvent(WatchListeningUiEventOnNextVerseClick.shared)
                },
                onPlayPause: { onEvent(WatchListeningUiEventOnPlayPauseClick.shared) }
            )
        } options: { close in
            options(close: close)
        }
    }

    /// `close` is for the next chapter, which is shown in the player.
    @ViewBuilder private func options(close: @escaping () -> Void) -> some View {
        if let next = state.nextTitle {
            WatchValueButton(text: WatchText.text("player_next"), value: next) {
                close()
                onEvent(WatchListeningUiEventOnNextChapterClick.shared)
            }
        }
        WatchOutputRow(device: state.outputDevice) { onEvent(WatchListeningUiEventOnOutputClick.shared) }
        WatchValueButton(text: WatchText.text("listening_speed"), value: WatchText.speed(state.settings.speed)) {
            onEvent(WatchListeningUiEventOnSpeedClick.shared)
        }
        WatchToggleRow(
            text: WatchText.text("listening_auto_next"),
            isOn: state.settings.isAutoNextEnabled,
            onToggle: { onEvent(WatchListeningUiEventOnAutoNextToggle(isEnabled: $0)) }
        )
        WatchValueButton(
            text: WatchText.text("listening_sleep_timer"),
            value: WatchText.sleepTimer(state.sleepTimer, end: "listening_timer_end_of_chapter")
        ) {
            onEvent(WatchListeningUiEventOnSleepTimerClick.shared)
        }
        WatchToggleRow(
            text: WatchText.text("listening_word_highlight"),
            isOn: state.settings.isWordHighlightEnabled,
            onToggle: { onEvent(WatchListeningUiEventOnWordHighlightToggle(isEnabled: $0)) }
        )
        WatchAiVoicesNote()
        Button(WatchText.text("listening_stop"), systemImage: "stop.fill") {
            onEvent(WatchListeningUiEventOnStopClick.shared)
        }
        .buttonBorderShape(.capsule)
    }
}
