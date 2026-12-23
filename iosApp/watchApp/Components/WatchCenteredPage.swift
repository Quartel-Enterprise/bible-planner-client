import SwiftUI

/// A short message alone on the screen, in its center, that scrolls when it is long.
struct WatchCenteredPage<Content: View>: View {
    @ViewBuilder let content: Content

    var body: some View {
        ScrollView {
            VStack(spacing: 2) {
                content
            }
            .multilineTextAlignment(.center)
            .frame(maxWidth: .infinity)
        }
        .scrollBounceBehavior(.basedOnSize)
        .defaultScrollAnchor(.center)
    }
}
