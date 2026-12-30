import SwiftUI
import WatchShared

/// Why the episodes, or the one the person asked for, can't be reached now.
struct WatchEpisodesUnavailablePage: View {
    let reason: WatchEpisodesUnavailableReason
    var noConnectionNote = "episodes_no_connection_note"
    var unavailableTitle = "episodes_unavailable_title"
    var nowPlaying: (any WatchNowPlayingModel)?
    var onOpenNowPlaying: () -> Void = {}
    let onRetryClick: () -> Void

    var body: some View {
        let isOffline = reason == .noConnection
        WatchButtonPage(
            buttonText: WatchText.text("try_again"),
            emphasis: .primary,
            onButtonClick: onRetryClick
        ) {
            if let nowPlaying {
                WatchNowPlayingButton(nowPlaying: nowPlaying, onClick: onOpenNowPlaying)
            }
            WatchMessage(
                symbol: isOffline ? "wifi.slash" : "exclamationmark.circle",
                title: WatchText.text(isOffline ? "no_connection_title" : unavailableTitle),
                note: WatchText.text(isOffline ? noConnectionNote : "connect_failed_note")
            )
        }
    }
}
