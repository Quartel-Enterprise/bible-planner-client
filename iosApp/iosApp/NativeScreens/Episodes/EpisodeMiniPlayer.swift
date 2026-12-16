import Shared
import SwiftUI

/// The episode playing, over every page but its player: the first scene's picture, the episode and its series with the
/// time left, play or pause, 10 seconds forward, and a way to stop; a tap on the picture or the text opens the player.
struct EpisodeMiniPlayer: View {
    /// The root's minimize of the watch page lands the stage on it.
    static let artworkSize: CGFloat = 40

    let player: EpisodeMiniPlayerUiModel
    let strings: EpisodePlayerText
    let onEvent: (any EpisodeMiniPlayerUiEvent) -> Void

    var body: some View {
        MiniPlayerCard(progress: player.progress?.floatValue) {
            controlsRow(isAccessory: false)
        }
    }

    /// The row alone, for the tab bar's accessory, which draws the glass capsule around it.
    var accessory: some View {
        controlsRow(isAccessory: true)
    }

    private var status: EpisodePlayerStatusKind {
        EpisodePlayerStatusKind(player.status)
    }

    private func controlsRow(isAccessory: Bool) -> some View {
        MiniPlayerRow(closeLabel: strings.text("mini_stop")) {
            onEvent(EpisodeMiniPlayerUiEventOnCloseClick.shared)
        } content: {
            Button {
                onEvent(EpisodeMiniPlayerUiEventOnClick.shared)
            } label: {
                EpisodeMiniPlayerArtwork(artwork: player.artwork, size: Self.artworkSize)
                    #if os(iOS)
                    .onGeometryChange(for: CGRect.self) { $0.frame(in: .global) } action: { frame in
                        if isAccessory {
                            EpisodeMiniPlayerArtworkFrame.accessory = frame
                        } else {
                            EpisodeMiniPlayerArtworkFrame.card = frame
                        }
                    }
                    #endif
            }
            .buttonStyle(.plain)
            .accessibilityHidden(true)
            MiniPlayerTitleButton(
                title: player.title,
                subtitle: subtitle,
                isPlaying: status == .playing || status == .paused ? status == .playing : nil,
                openHint: strings.text("mini_open_player")
            ) {
                onEvent(EpisodeMiniPlayerUiEventOnClick.shared)
            }
            playButton
            if status == .playing || status == .paused {
                Button {
                    onEvent(EpisodeMiniPlayerUiEventOnSkipForwardClick.shared)
                } label: {
                    Image(systemName: "goforward.10")
                        .frame(width: 44, height: 44)
                }
                .buttonStyle(.plain)
                .accessibilityLabel(strings.text("skip_forward"))
            }
        }
    }

    @ViewBuilder
    private var playButton: some View {
        if status == .loading {
            ProgressView()
                .frame(width: MiniPlayerPlayButton.size, height: MiniPlayerPlayButton.size)
        } else {
            MiniPlayerPlayButton(systemImage: playSymbol, label: strings.text(playLabelKey)) {
                onEvent(EpisodeMiniPlayerUiEventOnPlayPauseClick.shared)
            }
        }
    }

    private var playSymbol: String {
        switch status {
        case .playing: "pause.fill"
        case .failed: "arrow.clockwise"
        case .ended: "arrow.counterclockwise"
        case .loading, .paused: "play.fill"
        }
    }

    private var playLabelKey: String {
        switch status {
        case .playing: "pause"
        case .failed: "retry"
        case .ended: "listen_again"
        case .loading, .paused: "play"
        }
    }

    private var subtitle: String {
        switch status {
        case .loading: strings.text("loading")
        case .failed: strings.text("failed_title")
        case .ended: strings.text("finished")
        case .playing, .paused:
            strings.format("mini_subtitle", player.seriesTitle, strings.clock(Double(player.remainingSeconds)))
        }
    }
}

/// The episode's first scene, kept by its URL without the grant as the player keeps it, so the picture the player
/// already showed draws at once; a wash of the accent until it loads, or before the episode's files have.
private struct EpisodeMiniPlayerArtwork: View {
    let artwork: EpisodeArtworkUiModel?
    let size: CGFloat
    @State private var image: PlatformImage?

    var body: some View {
        ZStack {
            Color.accentColor.opacity(0.2)
            if let image {
                Image(platformImage: image)
                    .resizable()
                    .scaledToFill()
            }
        }
        .frame(width: size, height: size)
        .clipShape(RoundedRectangle(cornerRadius: 10, style: .continuous))
        // Keyed by the URL, so a renewed grant tries a failed download again; a cached picture still shows at once.
        .task(id: artwork?.imageUrl) {
            guard let artwork else {
                image = nil
                return
            }
            image = EpisodeSceneImages.shared.cachedImage(forKey: artwork.cacheKey)
            if image == nil {
                image = await EpisodeSceneImages.shared.image(for: artwork.imageUrl, key: artwork.cacheKey)
            }
        }
    }
}
