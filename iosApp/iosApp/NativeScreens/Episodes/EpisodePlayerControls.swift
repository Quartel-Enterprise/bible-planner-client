import Shared
import SwiftUI

struct EpisodeModeToggle: View {
    let mode: EpisodePlayerModeKind
    let strings: EpisodePlayerText
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    var body: some View {
        Picker(strings.text("mode"), selection: selection) {
            Text(strings.text("mode_video")).tag(EpisodePlayerModeKind.video)
            Text(strings.text("mode_podcast")).tag(EpisodePlayerModeKind.podcast)
        }
        .pickerStyle(.segmented)
        .labelsHidden()
    }

    private var selection: Binding<EpisodePlayerModeKind> {
        Binding(
            get: { mode },
            set: { picked in
                if picked != mode { onEvent(EpisodePlayerUiEventOnAudioOnlyToggle(isEnabled: picked.isAudioOnly)) }
            }
        )
    }
}

/// The episode's title, the chapters it covers and where it stands in the series.
struct EpisodeHeading: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(state.title)
                .font(.system(.title2, design: .serif).weight(.semibold))
                .lineLimit(2)
                .accessibilityAddTraits(.isHeader)
            Text(strings.headingDetails(state))
                .font(.subheadline)
                .foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

/// The position in the episode. While the person drags it, it and its times follow the finger rather than the
/// playback, which would pull it back, and the episode seeks only once they let go.
struct EpisodeProgressSlider: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    /// White over the full screen video, the secondary text color elsewhere.
    var labelStyle: Color? = nil
    var onScrubbingChange: (Bool) -> Void = { _ in }
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    @State private var draggedSeconds: Double?
    @State private var isDragging = false

    var body: some View {
        let duration = max(state.durationSeconds, 1)
        let shown = min(max(draggedSeconds ?? state.positionSeconds, 0), duration)
        VStack(spacing: 2) {
            Slider(
                value: Binding(
                    get: { shown },
                    set: { seconds in
                        draggedSeconds = seconds
                        // VoiceOver's adjustments don't drag, so they seek right away.
                        if !isDragging { seek(to: seconds) }
                    }
                ),
                in: 0...duration
            ) { isEditing in
                isDragging = isEditing
                onScrubbingChange(isEditing)
                if !isEditing, let draggedSeconds {
                    seek(to: draggedSeconds)
                }
            }
            .disabled(state.statusKind == .failed)
            .accessibilityLabel(strings.text("position"))
            .accessibilityValue(strings.clock(shown))
            HStack {
                Text(strings.clock(shown))
                Spacer()
                Text(strings.format("remaining", strings.clock(state.durationSeconds - shown)))
            }
            .font(.caption)
            .monospacedDigit()
            .foregroundStyle(labelStyle.map { AnyShapeStyle($0) } ?? AnyShapeStyle(.secondary))
            .accessibilityHidden(true)
        }
        // A drag belongs to the episode it began on, so the next one starts with the bar at its own position.
        .onChange(of: state.episodeNumber) {
            draggedSeconds = nil
        }
    }

    private func seek(to seconds: Double) {
        onEvent(EpisodePlayerUiEventOnSeek(positionSeconds: seconds))
        draggedSeconds = nil
    }
}

struct EpisodePlaybackButtons: View {
    let status: EpisodePlayerStatusKind
    let strings: EpisodePlayerText
    /// White over the full screen video, the tint elsewhere.
    var skipColor: Color? = nil
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    @ScaledMetric(relativeTo: .title) private var playSize: CGFloat = 68

    var body: some View {
        let isPlaying = status == .playing
        let canSkip = status != .failed && status != .loading
        HStack(spacing: 28) {
            skipButton("gobackward.15", label: "skip_backward", isEnabled: canSkip) {
                onEvent(EpisodePlayerUiEventOnSkipBackwardClick.shared)
            }
            Button {
                onEvent(EpisodePlayerUiEventOnPlayPauseClick.shared)
            } label: {
                ZStack {
                    if status == .loading {
                        ProgressView()
                            .tint(.white)
                    } else {
                        Image(systemName: isPlaying ? "pause.fill" : "play.fill")
                            .font(.system(size: playSize * 0.42))
                            .contentTransition(.symbolEffect(.replace))
                    }
                }
                .frame(width: playSize, height: playSize)
            }
            .buttonStyle(.borderedProminent)
            .buttonBorderShape(.circle)
            .accessibilityLabel(strings.text(isPlaying ? "pause" : "play"))
            skipButton("goforward.15", label: "skip_forward", isEnabled: canSkip) {
                onEvent(EpisodePlayerUiEventOnSkipForwardClick.shared)
            }
        }
        // Several buttons in one row, so each takes its own taps rather than the whole row's.
        .buttonStyle(.borderless)
        .frame(maxWidth: .infinity)
    }

    private func skipButton(
        _ symbol: String,
        label: String,
        isEnabled: Bool,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            Image(systemName: symbol)
                .font(.title)
                .frame(minWidth: 52, minHeight: 52)
        }
        .foregroundStyle(skipColor.map { AnyShapeStyle($0) } ?? AnyShapeStyle(.tint))
        .disabled(!isEnabled)
        .accessibilityLabel(strings.text(label))
    }
}

/// Speed, subtitles, audio language and sleep timer, each opening its sheet.
struct EpisodeSecondaryActions: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    var body: some View {
        HStack(spacing: 4) {
            action(.speed, systemImage: "gauge.with.dots.needle.67percent", label: strings.speed(state.speed))
            action(.subtitles, systemImage: "captions.bubble", label: strings.text("subtitles"))
            action(.audioLanguage, systemImage: "globe", label: strings.languageName(state.language))
            action(.sleepTimer, systemImage: "moon.zzz", label: sleepTimerLabel)
        }
        .buttonStyle(.borderless)
    }

    private var sleepTimerLabel: String {
        NativeEpisodePlayer.shared.getRemainingSeconds(sleepTimer: state.sleepTimer)
            .map { strings.clock($0.doubleValue) } ?? strings.text("sleep_timer")
    }

    private func action(_ sheet: EpisodePlayerSheetKind, systemImage: String, label: String) -> some View {
        Button {
            onEvent(EpisodePlayerUiEventOnSheetOpen(sheet: sheet.sheet))
        } label: {
            VStack(spacing: 4) {
                Image(systemName: systemImage)
                    .font(.title3)
                Text(label)
                    .font(.caption)
                    .lineLimit(1)
                    .minimumScaleFactor(0.8)
                    .monospacedDigit()
            }
            .frame(maxWidth: .infinity, minHeight: 44)
            .contentShape(Rectangle())
        }
        .accessibilityLabel(accessibilityLabel(sheet, label: label))
    }

    /// The sheet's name, and what it is set to where the button's text shows the setting.
    private func accessibilityLabel(_ sheet: EpisodePlayerSheetKind, label: String) -> String {
        switch sheet {
        case .subtitles: label
        case .speed: "\(strings.text("speed")), \(label)"
        case .audioLanguage: "\(strings.text("audio_language")), \(label)"
        case .sleepTimer: label == strings.text("sleep_timer") ? label : "\(strings.text("sleep_timer")), \(label)"
        }
    }
}

/// The next episode under the video: a tap plays it, or opens the paywall when it's Pro.
struct EpisodeNextCard: View {
    let next: EpisodeNextUiModel
    let bookName: String
    let strings: EpisodePlayerText
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(strings.text("up_next"))
                .font(.headline)
                .accessibilityAddTraits(.isHeader)
            Button {
                onEvent(EpisodePlayerUiEventOnNextEpisodeClick.shared)
            } label: {
                HStack(spacing: 14) {
                    Text(strings.format("episode_number", Int(next.number)))
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(Color.accentColor)
                    VStack(alignment: .leading, spacing: 2) {
                        Text(next.title)
                            .font(.body.weight(.semibold))
                            .foregroundStyle(.primary)
                            .lineLimit(1)
                        Text(strings.nextDetails(next, bookName: bookName))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    if next.isLocked {
                        Image(systemName: "lock.fill")
                            .foregroundStyle(.secondary)
                            .accessibilityLabel(strings.text("state_pro"))
                    }
                }
                .padding(16)
                .background(Color(uiColor: .secondarySystemBackground), in: RoundedRectangle(cornerRadius: 14))
                .contentShape(RoundedRectangle(cornerRadius: 14))
            }
            .buttonStyle(.plain)
            .accessibilityElement(children: .combine)
        }
    }
}
