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

    var body: some View {
        WatchMessagePage(
            symbol: isOffline ? "wifi.slash" : "exclamationmark.circle",
            title: WatchText.text(isOffline ? "no_connection_title" : unavailableTitle),
            note: WatchText.text(isOffline ? noConnectionNote : "connect_failed_note"),
            nowPlaying: nowPlaying,
            onOpenNowPlaying: onOpenNowPlaying,
            buttonText: WatchText.text("try_again"),
            onButtonClick: onRetryClick
        )
    }
}
