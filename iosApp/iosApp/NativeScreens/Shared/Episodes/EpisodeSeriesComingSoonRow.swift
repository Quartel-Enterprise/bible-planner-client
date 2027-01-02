import SwiftUI

/// A book whose series isn't published yet: its dimmed tile, its title and a note that the episodes are coming, with
/// nothing to open. One row for the Episodes list and the book page's card.
struct EpisodeSeriesComingSoonRow: View {
    let title: String
    let note: String
    let tileWidth: CGFloat

    var body: some View {
        HStack(spacing: 14) {
            EpisodeSeriesTile(imageUrl: nil, movingCover: nil)
                .frame(width: tileWidth)
                .opacity(0.5)
            VStack(alignment: .leading, spacing: 4) {
                Text(title)
                    .font(.headline)
                    .foregroundStyle(.secondary)
                Text(note)
                    .font(.footnote)
                    .foregroundStyle(.secondary)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .accessibilityElement(children: .combine)
    }
}
