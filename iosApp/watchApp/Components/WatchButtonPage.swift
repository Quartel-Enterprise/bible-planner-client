import SwiftUI

/// A page of the home with its main button always at the bottom of the screen, under text that scrolls when it is long.
struct WatchButtonPage<Content: View>: View {
    let buttonText: String
    let emphasis: WatchPageButton.Emphasis
    let onButtonClick: () -> Void
    @ViewBuilder let content: Content

    var body: some View {
        WatchTextPage { content }
            .safeAreaInset(edge: .bottom, spacing: 0) {
                WatchPageButton(text: buttonText, emphasis: emphasis, onClick: onButtonClick)
                    // The system's own margin, wider on the watches whose corners would cut the button's ends.
                    .scenePadding(.horizontal)
                    .padding(.top, 12)
                    .padding(.bottom, 10)
                    .background {
                        // A long text scrolls under the button, and would show around it.
                        LinearGradient(colors: [.clear, .black], startPoint: .top, endPoint: .center)
                    }
            }
            .ignoresSafeArea(.container, edges: .bottom)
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
