import SwiftUI
import WatchShared

/// The way back to the player that is on, from a page of the home. Leaving a player doesn't stop it.
///
/// Hardly taller than the line it takes the place of, since on a small watch a taller one pushes the actions off the page.
struct WatchNowPlayingButton: View {
    let nowPlaying: any WatchNowPlayingModel
    let onClick: () -> Void

    /// How far a finger still reaches the button around what it draws. Nothing beside it can be tapped.
    private let touchMargin: CGFloat = 10

    var body: some View {
        Button(action: onClick) {
            HStack(spacing: 4) {
                Image(systemName: nowPlaying.isPlaying ? "waveform" : "pause.fill")
                    .foregroundStyle(.tint)
                Text(nowPlaying.title)
                    .lineLimit(1)
                Image(systemName: "chevron.forward")
                    .imageScale(.small)
                    .foregroundStyle(.secondary)
            }
            .font(.caption2.weight(.semibold))
            .padding(.horizontal, 8)
            .padding(.vertical, 1.5)
            .background(.quaternary, in: .capsule)
            .padding(touchMargin)
            .contentShape(.rect)
        }
        .buttonStyle(.plain)
        .padding(-touchMargin)
        // Into the gap under the clock, or the page is just taller than the screen and a turn of the crown scrolls it instead
        // of changing the page.
        .padding(.top, -8)
        .accessibilityLabel(nowPlaying.title)
        .accessibilityValue(WatchText.text(nowPlaying.isPlaying ? "now_playing" : "now_playing_paused"))
        .accessibilityHint(WatchText.text("now_playing_open"))
    }
}

/// The first line of a page of the home: what is playing, or the page's own line. Not both, for lack of room.
struct WatchNowPlayingLine<Otherwise: View>: View {
    let nowPlaying: (any WatchNowPlayingModel)?
    let onClick: () -> Void
    @ViewBuilder let otherwise: Otherwise

    var body: some View {
        if let nowPlaying {
            WatchNowPlayingButton(nowPlaying: nowPlaying, onClick: onClick)
        } else {
            otherwise
        }
    }
}
