import SwiftUI
import WatchShared

/// The verse being read and its controls.
struct WatchListeningPlayerView: View {
    let state: WatchListeningUiStatePlayer
    let onEvent: (any WatchListeningUiEvent) -> Void

    var body: some View {
        WatchPlayerPage(
            title: state.title,
            status: WatchText.text("listening_verse", Int(state.verseNumber), Int(state.lastVerseNumber))
        ) { onScrollEnd in
            WatchReadVerseText(
                text: state.verseText,
                readRange: state.readRange.map { NSRange(location: Int($0.first), length: Int($0.last - $0.first) + 1) },
                isWordHighlighted: state.settings.isWordHighlightEnabled,
                onScrollEnd: onScrollEnd
            )
            WatchPlaybackControls(
                isPlaying: state.isPlaying,
                progress: nil,
                isOutlined: false,
                back: .init(symbol: "backward.end.fill", label: "listening_previous_verse") {
                    onEvent(WatchListeningUiEventOnPreviousVerseClick.shared)
                },
                forward: .init(symbol: "forward.end.fill", label: "listening_next_verse") {
                    onEvent(WatchListeningUiEventOnNextVerseClick.shared)
                },
                onPlayPause: { onEvent(WatchListeningUiEventOnPlayPauseClick.shared) }
            )
            Text(WatchText.text("listening_remaining_minutes", Int(state.remainingMinutes)))
                .font(.caption2)
                .foregroundStyle(.secondary)
                .frame(maxWidth: .infinity)
        } options: {
            options
        }
    }

    @ViewBuilder private var options: some View {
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
