import Shared
import SwiftUI

/// A series' tile, title and progress with a chevron, opening the series on a tap: one row for the Episodes list and
/// the book page's card, so a visual or accessibility fix lands in both.
struct EpisodeSeriesLinkRow<Footer: View>: View {
    let title: String
    let progress: String
    let tileWidth: CGFloat
    /// The series' cover, its first episode's thumbnail; nil keeps the generic tile.
    let imageUrl: String?
    /// The book whose series' cover moves over the picture, nil where it stays still.
    let movingCover: BookId?
    /// What the footer shows that VoiceOver should hear too, such as "Series complete".
    var accessibilityStatus: String? = nil
    let action: () -> Void
    @ViewBuilder let footer: () -> Footer

    var body: some View {
        Button(action: action) {
            HStack(spacing: 14) {
                EpisodeSeriesTile(imageUrl: imageUrl, movingCover: movingCover)
                    .frame(width: tileWidth)
                VStack(alignment: .leading, spacing: 4) {
                    Text(title)
                        .font(.headline)
                    Text(progress)
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                        .monospacedDigit()
                    footer()
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                Image(systemName: "chevron.forward")
                    .font(.footnote.weight(.semibold))
                    .foregroundStyle(.tertiary)
                    .accessibilityHidden(true)
            }
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(title)
        .accessibilityValue([progress, accessibilityStatus].compactMap { $0 }.joined(separator: ", "))
        .accessibilityAddTraits(.isButton)
        .accessibilityAction { action() }
    }
}
