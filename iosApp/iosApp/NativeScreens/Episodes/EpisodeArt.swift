import SwiftUI

/// The placeholder art every episode and series shares until they get pictures of their own: a 16:9 rounded tile
/// washed with the accent, with `content` centered on it and `overlays` laid over the whole tile.
private struct EpisodeArt<Content: View, Overlays: View>: View {
    @ViewBuilder let content: Content
    @ViewBuilder let overlays: Overlays

    var body: some View {
        Color.clear
            .aspectRatio(16 / 9, contentMode: .fit)
            .background {
                LinearGradient(
                    colors: [Color.accentColor.opacity(0.32), Color.accentColor.opacity(0.12)],
                    startPoint: .topLeading,
                    endPoint: .bottomTrailing
                )
                .background(.fill.tertiary)
            }
            .overlay { overlays }
            .overlay { content }
            .clipShape(RoundedRectangle(cornerRadius: 10, style: .continuous))
            .accessibilityHidden(true)
    }
}

/// An episode's tile: its number on a seal, a lock for a Pro episode, a check once heard, and how far it was heard.
/// Decorative: the row beside it says all of that to VoiceOver.
struct EpisodeTile: View {
    let episodeNumber: Int32
    let progressPercent: Int32
    let isFinished: Bool
    let isLocked: Bool

    var body: some View {
        EpisodeArt {
            Text("\(episodeNumber)")
                .font(.subheadline.weight(.bold).monospacedDigit())
                .foregroundStyle(.primary)
                .lineLimit(1)
                .minimumScaleFactor(0.6)
                .frame(width: 30, height: 30)
                .background(Color(uiColor: .systemBackground), in: Circle())
        } overlays: {
            // A scrim, so the white lock reads on the light tile too.
            Color.black.opacity(isLocked ? 0.45 : 0)
                .overlay(alignment: .topTrailing) {
                    // Both badges share a corner, so a locked episode shows its lock even once heard.
                    if isLocked {
                        Image(systemName: "lock.fill")
                            .font(.caption.weight(.semibold))
                            .foregroundStyle(.white)
                            .padding(6)
                    } else if isFinished {
                        Image(systemName: "checkmark.circle.fill")
                            .font(.footnote)
                            .foregroundStyle(Color.accentColor)
                            .background(Color(uiColor: .systemBackground), in: Circle())
                            .padding(5)
                    }
                }
                .overlay(alignment: .bottom) {
                    if !isFinished, progressPercent > 0 {
                        ProgressBar(fraction: CGFloat(min(max(progressPercent, 0), 100)) / 100)
                    }
                }
        }
    }
}

/// How far an episode was heard, along the tile's bottom edge.
private struct ProgressBar: View {
    let fraction: CGFloat

    var body: some View {
        Color.accentColor.opacity(0.25)
            .overlay(alignment: .leading) {
                GeometryReader { proxy in
                    Color.accentColor
                        .frame(width: proxy.size.width * fraction)
                }
            }
            .frame(height: 3)
    }
}

/// A series' tile, decorative: the row beside it names the series.
struct EpisodeSeriesTile: View {
    var body: some View {
        EpisodeArt {
            Image(systemName: "play.tv")
                .font(.title3)
                .foregroundStyle(Color.accentColor)
        } overlays: {
            EmptyView()
        }
    }
}
