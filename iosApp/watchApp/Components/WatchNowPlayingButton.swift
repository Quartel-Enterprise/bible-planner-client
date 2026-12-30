import SwiftUI
import WatchShared

/// The way back to the player that is on, from a page of the home. Leaving a player doesn't stop it.
struct WatchNowPlayingButton: View {
    let nowPlaying: any WatchNowPlayingModel
    let onClick: () -> Void

    var body: some View {
        WatchSmallButton(onClick: onClick) {
            Label {
                Text(nowPlaying.title)
            } icon: {
                Image(systemName: nowPlaying.isPlaying ? "waveform" : "pause.fill")
                    .foregroundStyle(.tint)
            }
        }
        .fixedSize(horizontal: false, vertical: true)
        .accessibilityLabel(nowPlaying.title)
        .accessibilityValue(WatchText.text(nowPlaying.isPlaying ? "now_playing" : "now_playing_paused"))
        .accessibilityHint(WatchText.text("now_playing_open"))
        .padding(.bottom, 2)
    }
}

/// The first line of a page of the home: what is playing, or the page's own line. Not both, since on a small watch one
/// line more pushes the actions off the page.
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
