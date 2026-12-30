import SwiftUI
import WatchShared

/// Says why there is nothing to show, or what is missing, with a button for what to do about it.
struct WatchMessagePage<Extra: View>: View {
    let symbol: String
    let title: String
    let note: String?
    var nowPlaying: (any WatchNowPlayingModel)?
    var onOpenNowPlaying: () -> Void = {}
    let buttonText: String
    let onButtonClick: () -> Void
    @ViewBuilder let extra: Extra

    var body: some View {
        WatchButtonPage(buttonText: buttonText, emphasis: .primary, onButtonClick: onButtonClick) {
            WatchMessage(
                symbol: symbol,
                title: title,
                note: note,
                nowPlaying: nowPlaying,
                onOpenNowPlaying: onOpenNowPlaying
            )
            extra
        }
    }
}

struct WatchMessage: View {
    let symbol: String
    let title: String
    let note: String?
    /// On a page of the home, takes the place of the symbol.
    var nowPlaying: (any WatchNowPlayingModel)?
    var onOpenNowPlaying: () -> Void = {}

    var body: some View {
        WatchNowPlayingLine(nowPlaying: nowPlaying, onClick: onOpenNowPlaying) {
            Image(systemName: symbol)
                .font(.title2)
                .foregroundStyle(.secondary)
                .padding(.bottom, 4)
                .accessibilityHidden(true)
        }
        Text(title)
            .font(.headline)
        if let note {
            Text(note)
                .font(.footnote)
                .foregroundStyle(.secondary)
        }
    }
}

extension WatchMessagePage where Extra == EmptyView {
    init(
        symbol: String,
        title: String,
        note: String?,
        nowPlaying: (any WatchNowPlayingModel)? = nil,
        onOpenNowPlaying: @escaping () -> Void = {},
        buttonText: String,
        onButtonClick: @escaping () -> Void
    ) {
        self.init(
            symbol: symbol,
            title: title,
            note: note,
            nowPlaying: nowPlaying,
            onOpenNowPlaying: onOpenNowPlaying,
            buttonText: buttonText,
            onButtonClick: onButtonClick
        ) {
            EmptyView()
        }
    }
}
