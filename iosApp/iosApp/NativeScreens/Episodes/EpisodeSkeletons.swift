import SwiftUI

/// Keeps the Episodes list and a series from stretching across a wide screen, their skeletons too.
let episodesMaxWidth: CGFloat = 760

/// The Episodes tab while its catalog loads: the continue card, then two groups of series rows.
struct EpisodesSkeleton: View {
    let label: String

    @ScaledMetric(relativeTo: .body) private var continueTileWidth: CGFloat = 120
    @ScaledMetric(relativeTo: .body) private var seriesTileWidth: CGFloat = 88

    var body: some View {
        SkeletonPage(label: label, maxWidth: episodesMaxWidth, spacing: 12) {
            EpisodeSkeletonSectionTitle(width: 150)
            EpisodeSkeletonCard {
                EpisodeSkeletonRow(tileWidth: continueTileWidth, lineWidths: [90, 180, 110])
            }
            ForEach(0..<2, id: \.self) { _ in
                EpisodeSkeletonSectionTitle(width: 120)
                EpisodeSkeletonCard {
                    ForEach(0..<3, id: \.self) { _ in
                        EpisodeSkeletonRow(tileWidth: seriesTileWidth, lineWidths: [110, 160])
                    }
                }
            }
        }
    }
}

/// A series while it loads: its header (cover, count, progress and the continue button), then a part of episodes.
struct EpisodeSeriesSkeleton: View {
    let label: String

    @ScaledMetric(relativeTo: .body) private var coverWidth: CGFloat = 132
    @ScaledMetric(relativeTo: .body) private var episodeTileWidth: CGFloat = 104

    var body: some View {
        SkeletonPage(label: label, maxWidth: episodesMaxWidth, spacing: 12) {
            EpisodeSkeletonCard {
                EpisodeSkeletonRow(tileWidth: coverWidth, lineWidths: [110, 170])
                SkeletonBlock(height: 4, cornerRadius: 2)
                SkeletonBlock(height: 50, cornerRadius: 25)
            }
            EpisodeSkeletonSectionTitle(width: 140)
            EpisodeSkeletonCard {
                ForEach(0..<5, id: \.self) { _ in
                    EpisodeSkeletonRow(tileWidth: episodeTileWidth, lineWidths: [50, 170, 120])
                }
            }
        }
    }
}

/// A row's 16:9 tile and its lines of text, each line as wide as `lineWidths` says.
private struct EpisodeSkeletonRow: View {
    let tileWidth: CGFloat
    let lineWidths: [CGFloat]

    var body: some View {
        HStack(spacing: 14) {
            SkeletonBlock(cornerRadius: 10)
                .frame(width: tileWidth)
                .aspectRatio(16 / 9, contentMode: .fit)
            VStack(alignment: .leading, spacing: 8) {
                ForEach(Array(lineWidths.enumerated()), id: \.offset) { _, width in
                    SkeletonBlock(height: 12, cornerRadius: 6)
                        .frame(maxWidth: width)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}

/// A list section's title above its card.
private struct EpisodeSkeletonSectionTitle: View {
    let width: CGFloat

    var body: some View {
        SkeletonBlock(height: 12, cornerRadius: 6)
            .frame(width: width)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.top, 12)
            .padding(.horizontal, 16)
    }
}

/// A grouped list's card holding rows.
private struct EpisodeSkeletonCard<Content: View>: View {
    @ViewBuilder let content: Content

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            content
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(GroupedCard.background, in: RoundedRectangle(cornerRadius: GroupedCard.cornerRadius, style: .continuous))
    }
}
