import Shared
import SwiftUI

/// The episode playing, over every page but its player, as YouTube's mini player: the stage itself, playing in a small
/// card in a corner of the window (the root drags it and places it), with play or pause and stop over the video and a
/// thin line for the progress; a tap anywhere else opens the player.
struct EpisodeMiniPlayer: View {
    /// The room between the card and the window's side.
    static let trailingMargin: CGFloat = 12
    static let cornerRadius: CGFloat = 12
    private static let minWidth: CGFloat = 184
    private static let maxWidth: CGFloat = 320
    private static let controlSize: CGFloat = 40

    let player: EpisodeMiniPlayerUiModel
    let strings: EpisodePlayerText
    let onEvent: (any EpisodeMiniPlayerUiEvent) -> Void
    /// The root measures the card's height at its width, so the height follows the width rather than an aspect ratio,
    /// which would shrink to whatever height it is offered first.
    @State private var width: CGFloat = 0

    /// Half the window's width on a phone, held between a size whose buttons still fit and one that doesn't cover an
    /// iPad or a Mac window. The root lays the card out at this width and lands the watch page's stage on it.
    static func videoWidth(availableWidth: CGFloat) -> CGFloat {
        min(max(availableWidth * 0.5, minWidth), maxWidth, max(availableWidth - 2 * trailingMargin, 0))
    }

    static func videoHeight(width: CGFloat) -> CGFloat {
        width * 9 / 16
    }

    var body: some View {
        ZStack {
            Button {
                onEvent(EpisodeMiniPlayerUiEventOnClick.shared)
            } label: {
                picture
                    .overlay {
                        LinearGradient(
                            stops: [
                                .init(color: .black.opacity(0.5), location: 0),
                                .init(color: .clear, location: 0.6),
                            ],
                            startPoint: .top,
                            endPoint: .bottom
                        )
                    }
            }
            .buttonStyle(.plain)
            .accessibilityLabel("\(player.title), \(player.seriesTitle)")
            .accessibilityHint(strings.text("mini_open_player"))
            HStack(spacing: 0) {
                playButton
                Spacer(minLength: 0)
                Button {
                    onEvent(EpisodeMiniPlayerUiEventOnCloseClick.shared)
                } label: {
                    Image(systemName: "xmark")
                        .font(.body.weight(.semibold))
                        .frame(width: Self.controlSize, height: Self.controlSize)
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel(strings.text("mini_stop"))
            }
            .foregroundStyle(EpisodeStageColors.text)
            .frame(maxHeight: .infinity, alignment: .top)
            if let progress = player.progress?.floatValue {
                progressLine(CGFloat(progress))
            }
        }
        .frame(maxWidth: .infinity)
        .frame(height: Self.videoHeight(width: width))
        .onGeometryChange(for: CGFloat.self) { $0.size.width } action: { width = $0 }
        // Dark in the light appearance too, as the watch page's stage is, so the tint is the one for a dark background.
        .environment(\.colorScheme, .dark)
        .clipShape(RoundedRectangle(cornerRadius: Self.cornerRadius, style: .continuous))
        .shadow(color: .black.opacity(0.25), radius: 8, y: 3)
    }

    /// Audio only shows the page's mark in place of the scenes.
    @ViewBuilder
    private var picture: some View {
        if player.isAudioOnly {
            EpisodeStageColors.background
                .overlay { EpisodeAudioOnlySymbol() }
        } else {
            EpisodeStagePicture(scenes: player.scenes)
        }
    }

    private var status: EpisodePlayerStatusKind {
        EpisodePlayerStatusKind(player.status)
    }

    @ViewBuilder
    private var playButton: some View {
        if status == .loading {
            ProgressView()
                .tint(EpisodeStageColors.text)
                .frame(width: Self.controlSize, height: Self.controlSize)
        } else {
            Button {
                onEvent(EpisodeMiniPlayerUiEventOnPlayPauseClick.shared)
            } label: {
                Image(systemName: playSymbol)
                    .font(.body.weight(.semibold))
                    .frame(width: Self.controlSize, height: Self.controlSize)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(strings.text(playLabelKey))
        }
    }

    private func progressLine(_ progress: CGFloat) -> some View {
        GeometryReader { proxy in
            ZStack(alignment: .leading) {
                Color.white.opacity(0.3)
                EpisodeStageColors.progress
                    .frame(width: proxy.size.width * min(max(progress, 0), 1))
            }
        }
        .frame(height: 3)
        .frame(maxHeight: .infinity, alignment: .bottom)
        .accessibilityHidden(true)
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
}

/// As YouTube's, the episode's video flung past a side docks there as a small tab on the edge, pointing back in, while
/// the episode goes on; a tap brings the video back. The root places it on the side and height of its corner.
struct EpisodeMiniDockTab: View {
    static let width: CGFloat = 28
    static let height: CGFloat = 64

    let corner: EpisodeMiniPlayerCorner
    let strings: EpisodePlayerText
    let onTap: () -> Void
    @Environment(\.layoutDirection) private var layoutDirection

    var body: some View {
        // The start side is the left one, or the right one in a right-to-left language.
        let isOnLeft = corner.isStart == (layoutDirection == .leftToRight)
        let radius = EpisodeMiniPlayer.cornerRadius
        Button(action: onTap) {
            Image(systemName: isOnLeft ? "chevron.right" : "chevron.left")
                .font(.body.weight(.semibold))
                .foregroundStyle(EpisodeStageColors.text)
                .frame(width: Self.width, height: Self.height)
                .background(
                    UnevenRoundedRectangle(
                        topLeadingRadius: isOnLeft ? 0 : radius,
                        bottomLeadingRadius: isOnLeft ? 0 : radius,
                        bottomTrailingRadius: isOnLeft ? radius : 0,
                        topTrailingRadius: isOnLeft ? radius : 0,
                        style: .continuous
                    )
                    .fill(EpisodeStageColors.background)
                )
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .environment(\.layoutDirection, .leftToRight)
        .shadow(color: .black.opacity(0.25), radius: 8, y: 3)
        .accessibilityLabel(strings.text("mini_show"))
    }
}
