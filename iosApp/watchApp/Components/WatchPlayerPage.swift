import SwiftUI
import WatchShared

/// What is playing and its controls, with the options under them. The crown is the volume, as in every player of the
/// watch, so the options are scrolled with the finger.
struct WatchPlayerPage<Player: View, Options: View>: View {
    let title: String
    let status: String
    /// Gets what gives the crown back to the volume, for a view in it that the finger scrolls.
    @ViewBuilder let player: (_ onScrollEnd: @escaping () -> Void) -> Player
    @ViewBuilder let options: Options

    @State private var volumeFocusRequests = 0

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 6) {
                VStack(alignment: .leading, spacing: 4) {
                    HStack {
                        Text(status)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                        Spacer(minLength: 4)
                        WatchVolumeControl(focusRequests: volumeFocusRequests)
                            .frame(width: 24, height: 24)
                    }
                    player { volumeFocusRequests += 1 }
                }
                VStack(spacing: 4) { options }
                    .padding(.top, 8)
            }
            .padding(.horizontal, 4)
        }
        .watchVolumeCrown(focusRequests: $volumeFocusRequests)
        .navigationTitle {
            Text(title)
                .foregroundStyle(.tint)
        }
    }
}

/// Play and pause between the two buttons that move through what is playing.
struct WatchPlaybackControls: View {
    struct Step {
        let symbol: String
        let label: String
        let onClick: () -> Void
    }

    let isPlaying: Bool
    /// How much was heard, from 0 to 1, as a ring around the play button. Nil draws no ring.
    let progress: Double?
    /// For the always-on screen, where a filled button would stay lit for the whole episode.
    let isOutlined: Bool
    let back: Step
    let forward: Step
    let onPlayPause: () -> Void

    var body: some View {
        HStack {
            stepButton(back)
            Spacer()
            Button(action: onPlayPause) {
                Image(systemName: isPlaying ? "pause.fill" : "play.fill")
                    .font(.title2)
                    .frame(width: 54, height: 54)
                    .background { playBackground }
                    .overlay { progressRing }
            }
            .accessibilityLabel(WatchText.text(isPlaying ? "listening_pause" : "listening_play"))
            .watchPrimaryGesture()
            Spacer()
            stepButton(forward)
        }
        .buttonStyle(.plain)
    }

    @ViewBuilder private var playBackground: some View {
        if isOutlined {
            Circle().strokeBorder(.quaternary, lineWidth: 1)
        } else {
            Circle().fill(.quaternary)
        }
    }

    @ViewBuilder private var progressRing: some View {
        if let progress {
            ZStack {
                Circle().stroke(.quaternary, lineWidth: 3)
                Circle()
                    .trim(from: 0, to: progress)
                    .stroke(.tint, style: .init(lineWidth: 3, lineCap: .round))
                    .rotationEffect(.degrees(-90))
            }
            .accessibilityHidden(true)
        }
    }

    private func stepButton(_ step: Step) -> some View {
        Button(action: step.onClick) {
            Image(systemName: step.symbol)
                .font(.title3)
                .frame(width: 44, height: 44)
                .contentShape(.circle)
        }
        .accessibilityLabel(WatchText.text(step.label))
    }
}

struct WatchAiVoicesNote: View {
    var body: some View {
        Text(WatchText.text("listening_ai_voices"))
            .font(.caption2)
            .foregroundStyle(.secondary)
            .multilineTextAlignment(.center)
            .padding(.vertical, 4)
    }
}
