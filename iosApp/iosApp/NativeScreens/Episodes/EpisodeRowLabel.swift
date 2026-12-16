import Shared
import SwiftUI

/// What an episode's row shows: its tile, a caption ("Ep. 3", or "Genesis · Ep. 3" in a search), its title, chapters
/// and length, and a trailing symbol for what a tap does. One label for the series page and the Episodes tab's search,
/// so a visual fix lands in both; each row adds its own button and accessibility.
struct EpisodeRowLabel: View {
    let row: EpisodeRowUiModel
    let caption: String
    let strings: EpisodesText

    @ScaledMetric(relativeTo: .body) private var tileWidth: CGFloat = 104

    private var playback: EpisodeRowPlaybackKind {
        EpisodeRowPlaybackKind(row.playback)
    }

    var body: some View {
        HStack(spacing: 14) {
            EpisodeTile(
                episodeNumber: row.number,
                progressPercent: row.progressPercent,
                isFinished: row.isFinished,
                isLocked: row.isLocked,
                imageUrl: row.thumbnailUrl
            )
            .frame(width: tileWidth)
            VStack(alignment: .leading, spacing: 2) {
                Text(caption)
                    .font(.caption)
                    .foregroundStyle(.secondary)
                Text(row.title)
                    .font(.subheadline.weight(.semibold))
                    .lineLimit(2)
                Text(strings.rowDetails(row))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            trailingSymbol
                .frame(width: 28)
                .accessibilityHidden(true)
        }
        .padding(.vertical, 2)
        .contentShape(Rectangle())
    }

    @ViewBuilder
    private var trailingSymbol: some View {
        if playback == .loading {
            ProgressView()
                .controlSize(.small)
        } else if playback == .playing {
            // A tap on the playing row opens the player rather than pausing it, so the row shows that it plays.
            Image(systemName: "waveform")
                .foregroundStyle(Color.accentColor)
        } else if row.isLocked {
            Image(systemName: "lock.fill")
                .foregroundStyle(.secondary)
        } else {
            Image(systemName: "play.fill")
                .foregroundStyle(Color.accentColor)
        }
    }
}
