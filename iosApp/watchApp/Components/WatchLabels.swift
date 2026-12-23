import SwiftUI

/// The small line in the app's color that opens a screen.
struct WatchKicker: View {
    let text: String

    var body: some View {
        Text(text)
            .font(.caption2.weight(.semibold))
            .foregroundStyle(.tint)
    }
}

struct WatchStreakLabel: View {
    let days: Int

    var body: some View {
        HStack(spacing: 4) {
            Image(systemName: "flame.fill")
                .foregroundStyle(Color(red: 1, green: 215 / 255, blue: 0))
                .accessibilityHidden(true)
            Text(WatchText.text("streak_days", days))
        }
        .font(.footnote.weight(.semibold))
    }
}
