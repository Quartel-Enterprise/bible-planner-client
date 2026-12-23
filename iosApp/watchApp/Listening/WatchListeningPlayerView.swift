import SwiftUI
import WatchShared

/// The verse being read and its controls, with the options under them. The crown is the volume, as in every player of
/// the watch, so the options are scrolled with the finger.
struct WatchListeningPlayerView: View {
    let state: WatchListeningUiStatePlayer
    let onEvent: (any WatchListeningUiEvent) -> Void

    @State private var volumeFocusRequests = 0

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 6) {
                player
                options
            }
            .padding(.horizontal, 4)
        }
        .watchVolumeCrown(focusRequests: $volumeFocusRequests)
        .navigationTitle {
            Text(state.title)
                .foregroundStyle(.tint)
        }
    }

    private var player: some View {
        VStack(alignment: .leading, spacing: 4) {
            HStack {
                Text(WatchText.text("listening_verse", Int(state.verseNumber), Int(state.lastVerseNumber)))
                    .font(.caption)
                    .foregroundStyle(.secondary)
                Spacer(minLength: 4)
                WatchVolumeControl(focusRequests: volumeFocusRequests)
                    .frame(width: 24, height: 24)
            }
            WatchReadVerseText(
                text: state.verseText,
                readRange: state.readRange.map { NSRange(location: Int($0.first), length: Int($0.last - $0.first) + 1) },
                isWordHighlighted: state.settings.isWordHighlightEnabled,
                onScrollEnd: { volumeFocusRequests += 1 }
            )
            playbackControls
            Text(WatchText.text("listening_remaining_minutes", Int(state.remainingMinutes)))
                .font(.caption2)
                .foregroundStyle(.secondary)
                .frame(maxWidth: .infinity)
        }
    }

    private var playbackControls: some View {
        HStack {
            verseButton(
                symbol: "backward.end.fill",
                label: "listening_previous_verse",
                event: WatchListeningUiEventOnPreviousVerseClick.shared
            )
            Spacer()
            Button {
                onEvent(WatchListeningUiEventOnPlayPauseClick.shared)
            } label: {
                Image(systemName: state.isPlaying ? "pause.fill" : "play.fill")
                    .font(.title2)
                    .frame(width: 54, height: 54)
                    .background(.quaternary, in: .circle)
            }
            .accessibilityLabel(WatchText.text(state.isPlaying ? "listening_pause" : "listening_play"))
            .watchPrimaryGesture()
            Spacer()
            verseButton(
                symbol: "forward.end.fill",
                label: "listening_next_verse",
                event: WatchListeningUiEventOnNextVerseClick.shared
            )
        }
        .buttonStyle(.plain)
    }

    private func verseButton(symbol: String, label: String, event: any WatchListeningUiEvent) -> some View {
        Button {
            onEvent(event)
        } label: {
            Image(systemName: symbol)
                .font(.title3)
                .frame(width: 44, height: 44)
                .contentShape(.circle)
        }
        .accessibilityLabel(WatchText.text(label))
    }

    private var options: some View {
        VStack(spacing: 4) {
            WatchValueButton(text: WatchText.text("listening_speed"), value: speed) {
                onEvent(WatchListeningUiEventOnSpeedClick.shared)
            }
            WatchToggleRow(
                text: WatchText.text("listening_auto_next"),
                isOn: state.settings.isAutoNextEnabled,
                onToggle: { onEvent(WatchListeningUiEventOnAutoNextToggle(isEnabled: $0)) }
            )
            WatchValueButton(text: WatchText.text("listening_sleep_timer"), value: sleepTimer) {
                onEvent(WatchListeningUiEventOnSleepTimerClick.shared)
            }
            WatchToggleRow(
                text: WatchText.text("listening_word_highlight"),
                isOn: state.settings.isWordHighlightEnabled,
                onToggle: { onEvent(WatchListeningUiEventOnWordHighlightToggle(isEnabled: $0)) }
            )
            Text(WatchText.text("listening_ai_voices"))
                .font(.caption2)
                .foregroundStyle(.secondary)
                .multilineTextAlignment(.center)
                .padding(.vertical, 4)
            Button(WatchText.text("listening_stop"), systemImage: "stop.fill") {
                onEvent(WatchListeningUiEventOnStopClick.shared)
            }
            .buttonBorderShape(.capsule)
        }
        .padding(.top, 8)
    }

    private var speed: String {
        WatchText.text(
            "listening_speed_value",
            listeningSpeedNumber(state.settings.speed, locale: WatchText.locale, minimumFractionDigits: 1)
        )
    }

    private var sleepTimer: String {
        switch state.sleepTimer {
        case .fifteenMinutes: WatchText.text("listening_timer_minutes", 15)
        case .thirtyMinutes: WatchText.text("listening_timer_minutes", 30)
        case .endOfChapter: WatchText.text("listening_timer_end_of_chapter")
        default: WatchText.text("listening_timer_off")
        }
    }
}
