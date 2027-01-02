import Shared
import SwiftUI

/// The position in the episode. While the person drags it, it and its times follow the finger rather than the
/// playback, which would pull it back, and the episode seeks only once they let go.
struct EpisodeProgressSlider: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    @State private var draggedSeconds: Double?
    @State private var isDragging = false
    @Environment(\.keySkipRun) private var keySkipRun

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
                if !isEditing, let draggedSeconds {
                    seek(to: draggedSeconds)
                }
            }
            .disabled(state.statusKind == .failed)
            .overlay {
                if let keySkipRun {
                    KeySkipBubble(run: keySkipRun, fraction: shown / duration)
                }
            }
            .accessibilityLabel(strings.text("position"))
            .accessibilityValue(strings.clock(shown))
            HStack {
                Text(strings.clock(shown))
                Spacer()
                Text(strings.format("remaining", strings.clock(state.durationSeconds - shown)))
            }
            .font(.caption)
            .monospacedDigit()
            .foregroundStyle(.secondary)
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
