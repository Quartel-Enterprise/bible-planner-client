import SwiftUI

/// What the app opens on until its first screen, the account's connection, lands.
struct WatchRootView: View {
    var body: some View {
        VStack(spacing: 8) {
            Image(systemName: "book.closed.fill")
                .font(.largeTitle)
                .foregroundStyle(.tint)
                .accessibilityHidden(true)
            Text(verbatim: "Bible Planner")
                .font(.headline)
        }
    }
}

#Preview {
    WatchRootView()
}
