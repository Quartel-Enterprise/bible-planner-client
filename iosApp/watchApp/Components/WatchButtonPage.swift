import SwiftUI

/// A page of the home with its main button always at the bottom of the screen, under text that scrolls when it is long.
struct WatchButtonPage<Content: View>: View {
    let buttonText: String
    let emphasis: WatchPageButton.Emphasis
    let onButtonClick: () -> Void
    @ViewBuilder let content: Content

    var body: some View {
        WatchTextPage { content }
            .safeAreaInset(edge: .bottom) {
                WatchPageButton(text: buttonText, emphasis: emphasis, onClick: onButtonClick)
            }
    }
}

/// A page of the home with text alone, from the leading edge.
struct WatchTextPage<Content: View>: View {
    @ViewBuilder let content: Content

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 1) {
                content
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.horizontal, 6)
        }
        .scrollBounceBehavior(.basedOnSize)
    }
}
