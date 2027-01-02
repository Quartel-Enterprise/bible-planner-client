import SwiftUI

/// "Series complete" with a trophy, on a series' header and a book's series card once every published episode was
/// heard to the end.
struct EpisodeSeriesCompletedBadge: View {
    let title: String

    var body: some View {
        Label(title, systemImage: "trophy.fill")
            .font(.caption.weight(.semibold))
            .foregroundStyle(Color.accentColor)
            .padding(.horizontal, 8)
            .padding(.vertical, 4)
            .background(Color.accentColor.opacity(0.14), in: Capsule())
    }
}
