import SwiftUI
import WatchShared

/// Why the episodes, or the one the person asked for, can't be reached now.
struct WatchEpisodesUnavailablePage: View {
    let reason: WatchEpisodesUnavailableReason
    var noConnectionNote = "episodes_no_connection_note"
    var unavailableTitle = "episodes_unavailable_title"
    let onRetryClick: () -> Void
    var nowPlaying: (any WatchNowPlayingModel)?
    var onOpenNowPlaying: () -> Void = {}

    private var isOffline: Bool {
        reason == .noConnection
    }

    /// What is playing takes its place, for lack of room.
    private var symbol: String? {
        if nowPlaying != nil { return nil }
        return isOffline ? "wifi.slash" : "exclamationmark.circle"
    }

    var body: some View {
        WatchButtonPage(
            buttonText: WatchText.text("try_again"),
            emphasis: .primary,
            onButtonClick: onRetryClick
        ) {
            if let nowPlaying {
                WatchNowPlayingButton(nowPlaying: nowPlaying, onClick: onOpenNowPlaying)
            }
            WatchMessage(
                symbol: symbol,
                title: WatchText.text(isOffline ? "no_connection_title" : unavailableTitle),
                note: WatchText.text(isOffline ? noConnectionNote : "connect_failed_note")
            )
        }
    }
}
