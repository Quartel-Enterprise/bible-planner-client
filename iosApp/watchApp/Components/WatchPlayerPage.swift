import SwiftUI
import WatchShared

/// What is playing and its controls, which `player` keeps at the bottom with a spacer, so a longer verse doesn't move them.
/// The crown is the volume, as in every player of the watch, and the options are on a
/// screen of their own (`watchPlayerOptions`).
struct WatchPlayerPage<Player: View, Options: View>: View {
    let title: String
    let details: [String]
    let status: String
    /// Gets what gives the crown back to the volume, for a view in it that the finger scrolls.
    @ViewBuilder let player: (_ onScrollEnd: @escaping () -> Void) -> Player
    @ViewBuilder let options: (_ close: @escaping () -> Void) -> Options

    @State private var volumeFocusRequests = 0

    var body: some View {
        GeometryReader { screen in
            // It only scrolls with a text size that leaves the controls off the screen.
            ScrollView {
                VStack(alignment: .leading, spacing: 4) {
                    HStack {
                        Text(status)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                        Spacer(minLength: 4)
                        WatchVolumeIndicator(focusRequests: volumeFocusRequests)
                    }
                    player { volumeFocusRequests += 1 }
                }
                .padding(.horizontal, 4)
                .frame(minHeight: screen.size.height, alignment: .top)
            }
            .scrollBounceBehavior(.basedOnSize)
            .watchVolumeCrown(focusRequests: $volumeFocusRequests)
        }
        .watchPlayerOptions(
            title: title,
            details: details,
            onClose: { volumeFocusRequests += 1 },
            options: options
        )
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
    /// How much was heard, from 0 to 1, as a ring around the play button.
    let progress: Double
    let back: Step
    let forward: Step
    let onPlayPause: () -> Void

    /// The players are used without looking, so a light tap on the wrist says that the button was hit.
    @State private var tapCount = 0
    @Environment(\.isLuminanceReduced) private var isLuminanceReduced

    var body: some View {
        HStack {
            stepButton(back)
            Spacer()
            Button {
                tapCount += 1
                onPlayPause()
            } label: {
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
        .sensoryFeedback(.selection, trigger: tapCount)
    }

    /// Outlined on the always-on screen, where a filled button would stay lit for as long as the audio plays.
    @ViewBuilder private var playBackground: some View {
        if isLuminanceReduced {
            Circle().strokeBorder(.quaternary, lineWidth: 1)
        } else {
            Circle().fill(.quaternary)
        }
    }

    @ViewBuilder private var progressRing: some View {
        if !isLuminanceReduced {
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
        Button {
            tapCount += 1
            step.onClick()
        } label: {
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
